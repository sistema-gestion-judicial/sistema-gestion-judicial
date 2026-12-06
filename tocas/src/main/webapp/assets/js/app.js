/* Comportamiento compartido: mostrar contraseña, modales sobre el backdrop y confirmaciones con modal. */

/* Los modales de Bootstrap se mueven a <body>: dentro de .app-layout (z-index propio) quedaban bajo el backdrop. */
function relocateModals() {
  document.querySelectorAll('.modal').forEach(function (m) { if (m.parentNode !== document.body) document.body.appendChild(m); });
}
relocateModals();
document.addEventListener('DOMContentLoaded', relocateModals);

/* Confirmación: reemplaza window.confirm() por #confirmModal (title/rows/warning/ok en data-confirm-*). */
(function () {
  var modalEl = null, okBtn = null, onOk = null;
  function parseRows(text) {
    return (text || '').split(';').filter(Boolean).map(function (r) { var i = r.indexOf('|'); return [r.slice(0, i), r.slice(i + 1)]; });
  }
  function ask(src, proceed) {
    modalEl = document.getElementById('confirmModal');
    if (!modalEl || !window.bootstrap) { if (window.confirm(src.dataset.confirm)) proceed(); return; }
    okBtn = document.getElementById('confirmOk');
    document.getElementById('confirmTitle').textContent = src.dataset.confirmTitle || 'CONFIRMAR';
    document.getElementById('confirmQuestion').textContent = src.dataset.confirm;
    var dl = document.getElementById('confirmRows'); dl.textContent = '';
    parseRows(src.dataset.confirmRows).forEach(function (r) {
      var dt = document.createElement('dt'); dt.textContent = r[0];
      var dd = document.createElement('dd'); dd.textContent = r[1];
      dl.appendChild(dt); dl.appendChild(dd);
    });
    var w = document.getElementById('confirmWarning');
    w.textContent = src.dataset.confirmWarning || ''; w.hidden = !src.dataset.confirmWarning;
    okBtn.textContent = src.dataset.confirmOk || 'Confirmar';
    onOk = proceed;
    bootstrap.Modal.getOrCreateInstance(modalEl).show();
  }
  document.addEventListener('click', function (e) {
    if (e.target.closest('#confirmOk')) {
      var fn = onOk; onOk = null;
      bootstrap.Modal.getOrCreateInstance(modalEl).hide();
      if (fn) fn();
      return;
    }
    var btn = e.target.closest('button[data-confirm]');
    if (btn) {
      e.preventDefault();
      ask(btn, function () { if (btn.form) btn.form.requestSubmit(btn); else btn.dispatchEvent(new Event('confirmed')); });
    }
  });
  document.addEventListener('submit', function (e) {
    var form = e.target;
    if (form.dataset && form.dataset.confirm && !form._confirmed) {
      e.preventDefault();
      ask(form, function () { form._confirmed = true; form.requestSubmit(); });
    }
  });
})();

document.addEventListener('click', function (e) {
  var toggle = e.target.closest('[data-toggle-password]');
  if (toggle) {
    var input = document.querySelector(toggle.dataset.togglePassword);
    var show = input.type === 'password';
    input.type = show ? 'text' : 'password';
    toggle.textContent = show ? 'Ocultar' : 'Mostrar';
  }
});

/* Panel de notificaciones de la barra superior: pestañas Todas / Sin leer, muestra las 2 más recientes. */
(function () {
  var menu = document.querySelector('.notif-menu');
  if (!menu) return;
  var MAX = 2;
  function apply(filter) {
    var shown = 0;
    menu.querySelectorAll('.nm-row').forEach(function (r) {
      var match = filter === 'all' || r.classList.contains('unread');
      var show = match && shown < MAX;
      r.hidden = !show; if (show) shown++;
    });
    var empty = menu.querySelector('.nm-empty[hidden], .nm-empty.js-empty');
    if (empty) { empty.classList.add('js-empty'); empty.hidden = !(filter === 'unread' && shown === 0); }
    menu.querySelectorAll('.nm-tab').forEach(function (t) {
      var on = t.dataset.nmFilter === filter;
      t.classList.toggle('active', on); t.setAttribute('aria-pressed', on ? 'true' : 'false');
    });
  }
  menu.querySelectorAll('.nm-tab').forEach(function (t) {
    t.addEventListener('click', function () { apply(t.dataset.nmFilter); });
  });
  apply('all');
})();

/* Mis tocas: menú de estado propio y "Quitar fechas" del rango */
(function () {
  var input = document.getElementById('statusInput');
  if (input) {
    document.querySelectorAll('.js-status-option').forEach(function (b) {
      b.addEventListener('click', function () {
        input.value = b.dataset.value;
        document.getElementById('statusLabel').textContent = b.textContent;
        document.querySelectorAll('.js-status-option').forEach(function (o) { o.classList.toggle('active', o === b); o.removeAttribute('aria-current'); });
        b.setAttribute('aria-current', 'true');
        var btn = b.closest('.dropdown').querySelector('.select-btn');
        btn.setAttribute('aria-label', 'Estado: ' + b.textContent);
        btn.focus();
      });
    });
  }
  document.querySelectorAll('.js-clear-dates').forEach(function (b) {
    b.addEventListener('click', function () {
      var menu = b.closest('.range-menu');
      menu.querySelectorAll('input[type=date]').forEach(function (i) { i.value = ''; });
    });
  });
})();
