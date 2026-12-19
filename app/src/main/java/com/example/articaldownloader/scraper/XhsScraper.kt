package com.example.articaldownloader.scraper

import dev.webdroid.Page
import dev.webdroid.WaitUntil
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject

object XhsScraper {

    /** 从 __INITIAL_STATE__ 里按 imageList 顺序取当前笔记的图片，返回 {title, images}。 */
    private val JS_EXTRACT_STATE = """
        (function(noteId){
          try {
            var state = window.__INITIAL_STATE__ || window.__INITIAL_SSR_STATE__;
            if (!state || !state.note) return { title: '', images: [] };
            var map = state.note.noteDetailMap;
            var entry = map ? map[noteId] : null;
            var candidate = entry ? (entry.note || entry) : null;
            var title = '';
            var images = [];
            if (candidate) {
              title = candidate.title || '';
              var list = candidate.imageList || [];
              for (var i = 0; i < list.length; i++) {
                var item = list[i];
                if (!item) continue;
                var picked = null;
                var keys = ['urlDefault','url','masterUrl','urlPre'];
                for (var k = 0; k < keys.length; k++) {
                  var u = item[keys[k]];
                  if (u && typeof u === 'string' && /^(https?:)?\/\//.test(u)) { picked = u; break; }
                }
                if (picked === null && item.infoList) {
                  for (var j = 0; j < item.infoList.length; j++) {
                    var info = item.infoList[j];
                    if (info && info.url && /^(https?:)?\/\//.test(info.url)) { picked = info.url; break; }
                  }
                }
                if (picked !== null) images.push(picked);
              }
            }
            return { title: title, images: images };
          } catch (e) { return { title: '', images: [] }; }
        })
    """.trimIndent()

    /** 滚到底 + 强制懒加载 + 给轮播发方向键，触发切图加载。 */
    private val JS_SCROLL_AND_LOAD = """
        (function(){
          for (var i = 0; i < 4; i++) {
            window.scrollBy(0, document.body ? document.body.scrollHeight : 10000);
          }
          var root = document.querySelector('#noteContainer, .note-container, .note-detail, #noteSlideBox') || document;
          var imgs = root.querySelectorAll('img');
          for (var j = 0; j < imgs.length; j++) {
            var img = imgs[j];
            if (!img.src || img.src.indexOf('data:') === 0) {
              var lazy = img.getAttribute('data-src') || img.getAttribute('data-original') || img.getAttribute('data-lazy-src');
              if (lazy) img.src = lazy;
            }
          }
          for (var k = 0; k < 20; k++) {
            window.dispatchEvent(new KeyboardEvent('keydown', { key: 'ArrowRight', code: 'ArrowRight', bubbles: true }));
          }
          window.scrollTo(0, 0);
          return true;
        })
    """.trimIndent()

    /**
     * 从笔记 DOM 里取图片地址（不依赖 naturalWidth 渲染，屏蔽图片加载也能用），
     * 靠祖先容器过滤 + Kotlin 侧域名过滤排除头像/评论/推荐流，返回 URL 数组。
     */
    private val JS_NOTE_IMAGES = """
        (function(){
          var scope = document.querySelector('#noteContainer') || document.querySelector('.note-container') || document.querySelector('.note-detail') || document.querySelector('#noteSlideBox') || document.body;
          function badAncestor(el) {
            for (var cur = el; cur && cur !== scope; cur = cur.parentElement) {
              var cls = (typeof cur.className === 'string') ? cur.className : '';
              var id = cur.id || '';
              if (/(comment|recommend|related|thumb|avatar|sidebar|feed)/i.test(cls + ' ' + id)) return true;
            }
            return false;
          }
          var candidates = Array.prototype.slice.call(scope.querySelectorAll('img')).filter(function(img){ return !badAncestor(img); });
          var urls = [];
          var seen = {};
          for (var i = 0; i < candidates.length; i++) {
            var img = candidates[i];
            var values = [img.getAttribute('data-src'), img.getAttribute('data-original'), img.currentSrc, img.src];
            for (var j = 0; j < values.length; j++) {
              var v = values[j];
              if (v && /^https?:\/\//.test(v)) {
                var u = v.replace(/&amp;/g, '&').trim();
                if (!seen[u]) { seen[u] = true; urls.push(u); }
              }
            }
          }
          return urls;
        })
    """.trimIndent()

    suspend fun scrape(page: Page, url: String, includeAll: Boolean = false): ScrapedImages {
        val noteId = UrlUtil.extractNoteId(url)
        page.goto(url, WaitUntil.Load, 60_000)

        try {
            page.waitForFunction(
                "!!window.__INITIAL_STATE__ || !!window.__INITIAL_SSR_STATE__ || document.images.length > 2",
                15_000,
            )
        } catch (_: Exception) {
        }
        delay(1200)

        val current = page.url()
        if (current.contains("/login") || current.contains("website-login")) {
            throw ScrapeException("被重定向到登录/安全验证页，请先登录小红书")
        }
        val resolvedId = UrlUtil.extractNoteId(current).ifBlank { noteId }

        var stateTitle = ""
        val stateUrls = mutableListOf<String>()
        try {
            val raw = page.evaluate("$JS_EXTRACT_STATE(${JSONObject.quote(resolvedId)})")
            if (!raw.isNullOrBlank()) {
                val obj = JSONObject(raw)
                stateTitle = obj.optString("title", "")
                val arr = obj.optJSONArray("images")
                if (arr != null) for (i in 0 until arr.length()) stateUrls.add(arr.optString(i))
            }
        } catch (_: Exception) {
        }

        val domUrls = mutableListOf<String>()
        try {
            page.evaluate(JS_SCROLL_AND_LOAD)
            delay(800)
            val raw = page.evaluate(JS_NOTE_IMAGES)
            if (!raw.isNullOrBlank()) {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) domUrls.add(arr.optString(i))
            }
        } catch (_: Exception) {
        }

        val urls = UrlUtil.selectBestUrls(stateUrls + domUrls, includeAll)

        val title = stateTitle.ifBlank {
            page.title().replace(Regex("\\s*-\\s*小红书\\s*$"), "").trim().ifBlank { resolvedId }
        }

        return ScrapedImages(
            id = resolvedId,
            title = title,
            pageUrl = current,
            imageUrls = urls,
            userAgent = BrowserHost.DEFAULT_UA,
            cookieHeader = BrowserHost.collectCookieHeader(page),
        )
    }
}
