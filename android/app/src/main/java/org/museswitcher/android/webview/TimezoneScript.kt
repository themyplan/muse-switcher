package org.museswitcher.android.webview

/**
 * Per-account timezone lock script, injected at document start so the page
 * never reads the device timezone first.
 *
 * Unlike the old name-only patch, this makes the page's clock consistent:
 * Intl defaults, resolvedOptions().timeZone, Date local getters,
 * getTimezoneOffset and toLocale* all report the account timezone.
 * The device clock itself is untouched; only this WebView page sees it.
 */
object TimezoneScript {
    private val VALID_TZ = Regex("^[A-Za-z0-9_+\\-/]{1,64}$")

    fun isValid(timezone: String?): Boolean =
        !timezone.isNullOrBlank() && VALID_TZ.matches(timezone.trim())

    /** Returns the script for [timezone], or null when unset/invalid. */
    fun scriptFor(timezone: String?): String? {
        val tz = timezone?.trim().orEmpty()
        if (!isValid(tz)) return null
        return SCRIPT.replace("__MUSE_TZ__", tz)
    }

    private val SCRIPT = """
(function(){
  try {
    var TZ = "__MUSE_TZ__";
    if (window.__museTimezoneLock === TZ) return;
    window.__museTimezoneLock = TZ;
    var OrigDTF = Intl.DateTimeFormat;
    var OrigDate = Date;

    function partsOf(date) {
      var fmt = new OrigDTF("en-US", {
        timeZone: TZ, hourCycle: "h23", weekday: "short",
        year: "numeric", month: "2-digit", day: "2-digit",
        hour: "2-digit", minute: "2-digit", second: "2-digit"
      });
      var out = {};
      fmt.formatToParts(date).forEach(function(p){ out[p.type] = p.value; });
      out.hour = parseInt(out.hour, 10) % 24;
      return out;
    }
    function offsetMinutes(date) {
      var p = partsOf(date);
      var asUTC = OrigDate.UTC(+p.year, +p.month - 1, +p.day, p.hour, +p.minute, +p.second);
      return Math.round((asUTC - Math.floor(date.getTime() / 1000) * 1000) / 60000);
    }

    // Intl.DateTimeFormat: default to the account timezone.
    function PatchedDTF(locales, options) {
      var opts = {};
      if (options) { for (var k in options) opts[k] = options[k]; }
      if (!opts.timeZone) opts.timeZone = TZ;
      return new OrigDTF(locales, opts);
    }
    PatchedDTF.prototype = OrigDTF.prototype;
    PatchedDTF.supportedLocalesOf = OrigDTF.supportedLocalesOf.bind(OrigDTF);
    Intl.DateTimeFormat = PatchedDTF;
    var origResolved = OrigDTF.prototype.resolvedOptions;
    OrigDTF.prototype.resolvedOptions = function() {
      var r = origResolved.apply(this, arguments);
      if (!r.timeZone) r.timeZone = TZ;
      return r;
    };

    // Date local getters in the account timezone.
    var D = OrigDate.prototype;
    var weekdays = {Sun:0, Mon:1, Tue:2, Wed:3, Thu:4, Fri:5, Sat:6};
    D.getTimezoneOffset = function(){ return -offsetMinutes(this); };
    D.getFullYear = function(){ return +partsOf(this).year; };
    D.getMonth = function(){ return +partsOf(this).month - 1; };
    D.getDate = function(){ return +partsOf(this).day; };
    D.getDay = function(){ return weekdays[partsOf(this).weekday]; };
    D.getHours = function(){ return partsOf(this).hour; };
    D.getMinutes = function(){ return +partsOf(this).minute; };
    D.getSeconds = function(){ return +partsOf(this).second; };

    // toLocale* default to the account timezone.
    ["toLocaleString", "toLocaleDateString", "toLocaleTimeString"].forEach(function(name){
      var orig = D[name];
      D[name] = function(locales, options) {
        var opts = {};
        if (options) { for (var k in options) opts[k] = options[k]; }
        if (!opts.timeZone) opts.timeZone = TZ;
        return orig.call(this, locales, opts);
      };
    });

    // toString family: render wall time in the account timezone.
    var origToString = D.toString;
    D.toString = function() {
      try {
        var p = partsOf(this);
        var off = offsetMinutes(this);
        var sign = off < 0 ? "-" : "+";
        var abs = Math.abs(off);
        var pad = function(n){ return (n < 10 ? "0" : "") + n; };
        return p.weekday + " " +
          ["Jan","Feb","Mar","Apr","May","Jun","Jul","Aug","Sep","Oct","Nov","Dec"][+p.month - 1] +
          " " + p.day + " " + p.year + " " + pad(p.hour) + ":" + p.minute + ":" + p.second +
          " GMT" + sign + pad(Math.floor(abs / 60)) + pad(abs % 60) + " (" + TZ + ")";
      } catch (_) { return origToString.call(this); }
    };
  } catch (_) {}
})();
""".trimIndent()
}
