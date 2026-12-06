/* Configuración visual: colores institucionales (GET /admin?appearance, POST /admin con JSON). */
(function () {
  "use strict";
  var form = document.getElementById("appearanceForm");
  if (!form) return;
  var ctx = document.body.dataset.ctx || "";
  var ORIGINAL = { colorPrincipal: "#2E3B2B", colorSecundario: "#DBE3D6", colorFondo: "#F7F5F3",
                   colorNueva: "#1E5594", colorProxima: "#BF9B6C", colorConcluida: "#2F7A4B" };
  var HEX = /^#[0-9A-Fa-f]{6}$/;
  var inputs = form.querySelectorAll("input[type=color]");
  var saved = null;

  function notice(text, kind) {
    if (window.adminNotice) window.adminNotice(text, kind);
  }
  function hexField(key) { return form.querySelector('[data-hex="' + key + '"]'); }
  function values() {
    var v = {};
    inputs.forEach(function (i) { v[i.dataset.key] = i.value.toUpperCase(); });
    return v;
  }
  function mix(hex, pct) { return "color-mix(in srgb, " + hex + " " + pct + "%, #fff)"; }

  /** WCAG contrast of white text over a color. */
  function contrastWithWhite(hex) {
    var n = parseInt(hex.slice(1), 16);
    var lum = [(n >> 16) & 255, (n >> 8) & 255, n & 255].map(function (c) {
      c /= 255;
      return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    });
    var l = 0.2126 * lum[0] + 0.7152 * lum[1] + 0.0722 * lum[2];
    return 1.05 / (l + 0.05);
  }

  function preview() {
    var v = values(), pv = document.getElementById("appearancePreview");
    pv.querySelector(".pv-screen").style.background = v.colorFondo;
    pv.querySelector(".pv-nav").style.background = mix(v.colorSecundario, 70);
    pv.querySelector(".pv-table thead").style.background = mix(v.colorSecundario, 85);
    pv.querySelector(".pv-nav .on").style.borderColor = v.colorPrincipal;
    // the real buttons and tags, with the glass border the theme gives them (ThemeService.buttons)
    var p = v.colorPrincipal, b1 = pv.querySelector(".pv-btn"), b2 = pv.querySelector(".pv-btn-2");
    b1.style.background = "linear-gradient(180deg, rgba(255,255,255,.044) 0%, rgba(255,255,255,0) 55%), " + p;
    b1.style.setProperty("--rim", "linear-gradient(170deg, rgba(255,255,255,.9) 0%, color-mix(in srgb, " + p + " 55%, #fff) 39.3%, "
      + "color-mix(in srgb, " + p + " 40%, rgba(255,255,255,.82)) 71.4%)");
    b2.style.color = p;
    b2.style.setProperty("--rim", "linear-gradient(170deg, #fff 0%, color-mix(in srgb, " + p + " 70%, transparent) 39.3%, rgba(255,255,255,.9) 71.4%)");
    pv.querySelectorAll("[data-pv]").forEach(function (t) {
      var c = v[t.dataset.pv];
      t.style.background = mix(c, 14);
      t.style.color = t.dataset.pv === "colorProxima" ? "" : "color-mix(in srgb, " + c + " 85%, #000)";
      t.style.setProperty("--rim-c", c);
    });
    inputs.forEach(function (i) {
      var h = hexField(i.dataset.key);
      if (document.activeElement !== h) h.value = i.value.toUpperCase();
      h.classList.remove("is-error");
    });
    var ratio = contrastWithWhite(v.colorPrincipal);
    var note = document.getElementById("contrastNote");
    note.classList.toggle("is-low", ratio < 4.5);
    note.textContent = ratio < 4.5
      ? "Contraste bajo: el texto blanco de los botones se leerá con dificultad. Use un color principal más oscuro."
      : "Contraste adecuado con el texto.";
    document.getElementById("unsavedTag").hidden = saved === null || JSON.stringify(v) === JSON.stringify(saved);
  }
  function fill(v) {
    inputs.forEach(function (i) { if (v[i.dataset.key]) i.value = v[i.dataset.key].toLowerCase(); });
    preview();
  }

  inputs.forEach(function (i) { i.addEventListener("input", preview); });
  form.querySelectorAll("[data-hex]").forEach(function (h) {
    h.addEventListener("input", function () {
      var value = h.value.trim();
      if (value && value.charAt(0) !== "#") value = "#" + value;
      if (HEX.test(value)) {
        form.querySelector('input[type=color][data-key="' + h.dataset.hex + '"]').value = value.toLowerCase();
        preview();
      } else {
        h.classList.add("is-error");
      }
    });
    h.addEventListener("blur", preview);
  });
  document.getElementById("appearanceReset").addEventListener("click", function () {
    fill(ORIGINAL);
    notice("Se cargaron los colores originales. Pulse «Guardar cambios» para aplicarlos.", "info");
  });
  form.addEventListener("submit", function (e) {
    e.preventDefault();
    fetch(ctx + "/admin", { method: "POST", credentials: "same-origin",
      headers: { "Content-Type": "application/json" }, body: JSON.stringify(values()) })
      .then(function (r) { return r.json().then(function (j) { return { ok: r.ok, j: j }; }); })
      .then(function (res) {
        if (!res.ok) throw new Error((res.j && res.j.error && res.j.error.message) || "No se pudieron guardar los colores.");
        notice("Colores guardados. Todas las pantallas de Tocas ya los usan.");
        setTimeout(function () { location.reload(); }, 900);
      })
      .catch(function (err) { notice(err.message, "error"); });
  });
  fetch(ctx + "/admin?appearance", { credentials: "same-origin" })
    .then(function (r) { return r.json(); })
    .then(function (v) { saved = v; fill(v); })
    .catch(function () { saved = ORIGINAL; fill(ORIGINAL); });
})();
