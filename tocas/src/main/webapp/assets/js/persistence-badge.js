(function () {
  var badge = document.getElementById('persistBadge');
  if (!badge) return;
  var label = badge.querySelector('.sb-persist-text');

  function paint(mode) {
    var known = mode === 'MYSQL' || mode === 'RAM';
    badge.classList.toggle('is-mysql', mode === 'MYSQL');
    badge.classList.toggle('is-ram', mode === 'RAM');
    label.textContent = mode === 'MYSQL' ? 'BD: MySQL' : mode === 'RAM' ? 'Modo Respaldo: RAM' : 'Comprobando…';
    badge.title = !known ? 'Estado de la persistencia'
      : mode === 'MYSQL' ? 'Los cambios se guardan en MySQL.'
      : 'MySQL no está disponible: los cambios viven en memoria y se pierden al detener Tomcat.';
  }

  function refresh() {
    fetch(badge.getAttribute('data-url'), { headers: { Accept: 'application/json' }, cache: 'no-store', credentials: 'same-origin' })
      .then(function (r) { return r.json(); })
      .then(function (j) { paint(j && j.persistence === 'MYSQL' ? 'MYSQL' : 'RAM'); })
      .catch(function () { /* keeps the last known state */ });
  }

  paint(badge.getAttribute('data-mode'));
  refresh();
  setInterval(refresh, 30000);
})();
