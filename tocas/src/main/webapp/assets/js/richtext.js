/*
 * Editor de texto enriquecido (estilo Word) para el registro de la ponencia y la resolución.
 * Tamaño de letra y color en cualquier barra .editor-toolbar; en las barras .rt-toolbar también los botones
 * de formato (la resolución los maneja editor.js). El servidor solo conserva este formato (RichText).
 */
(function () {
  "use strict";
  var last = null; // último editor con el cursor
  function editable(el) { return el && el.isContentEditable && el.closest(".paper-edit, .rt-edit"); }
  document.addEventListener("focusin", function (e) { var ed = editable(e.target); if (ed) last = ed; });
  function ensureFocus() {
    if (!editable(document.activeElement)) {
      var ed = last || document.querySelector(".paper-edit, .rt-edit");
      if (ed) ed.focus();
    }
  }
  function changed() {
    var ed = last || document.querySelector(".paper-edit, .rt-edit");
    if (ed) ed.dispatchEvent(new Event("input", { bubbles: true }));
  }
  try { document.execCommand("styleWithCSS", false, false); } catch (e) { /* ignorar */ }

  document.querySelectorAll(".editor-toolbar").forEach(function (bar) {
    var size = bar.querySelector(".tb-size");
    if (size) size.addEventListener("change", function () {
      if (!size.value) return;
      ensureFocus();
      document.execCommand("fontSize", false, size.value);
      size.value = "";
      changed();
    });
    bar.querySelectorAll("button.tb-color").forEach(function (b) {
      b.addEventListener("mousedown", function (e) {
        e.preventDefault();
        ensureFocus();
        document.execCommand("foreColor", false, b.dataset.color);
        changed();
      });
    });
    var any = bar.querySelector(".tb-color-input");
    if (any) any.addEventListener("input", function () {
      ensureFocus();
      document.execCommand("foreColor", false, any.value);
      changed();
    });
    if (!bar.classList.contains("rt-toolbar")) return;
    bar.querySelectorAll(".tb-btn[data-cmd]").forEach(function (b) {
      b.addEventListener("mousedown", function (e) {
        e.preventDefault();
        ensureFocus();
        document.execCommand(b.dataset.cmd, false, null);
        changed();
      });
    });
  });

  /* Registro de la ponencia: el editor vuelca su HTML en el campo oculto al enviar */
  document.querySelectorAll("form[data-rich]").forEach(function (form) {
    var ed = form.querySelector(".rt-edit");
    var field = form.querySelector('input[name="' + form.dataset.rich + '"]');
    var error = form.querySelector(".rt-error");
    ed.addEventListener("paste", function (e) {
      var text = (e.clipboardData || window.clipboardData).getData("text/plain");
      if (text == null) return;
      e.preventDefault();
      document.execCommand("insertText", false, text);
    });
    ed.addEventListener("keydown", function (e) {
      if ((e.ctrlKey || e.metaKey) && e.key === "Enter") { e.preventDefault(); form.requestSubmit(); }
    });
    ed.addEventListener("input", function () { if (error) error.textContent = ""; });
    form.addEventListener("submit", function (e) {
      var text = ed.innerText.replace(/\s+/g, " ").trim();
      if (!text) {
        e.preventDefault();
        if (error) error.textContent = "Escriba lo que sucede en la ponencia antes de agregar la anotación.";
        ed.focus();
        return;
      }
      if (text.length > 2000) {
        e.preventDefault();
        if (error) error.textContent = "La anotación no puede exceder 2000 caracteres (lleva " + text.length + ").";
        return;
      }
      field.value = ed.innerHTML;
      var b = form.querySelector('button[type="submit"]');
      if (b) b.disabled = true;
    });
  });
})();
