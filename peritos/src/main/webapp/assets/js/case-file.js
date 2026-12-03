(function () {
  const tabs = document.querySelectorAll('[data-doc-tab]');
  tabs.forEach(function (tab) {
    tab.addEventListener('click', function () {
      tabs.forEach(function (other) {
        other.classList.toggle('active', other === tab);
      });
      document.querySelectorAll('[data-doc-panel]').forEach(function (panel) {
        panel.hidden = panel.dataset.docPanel !== tab.dataset.docTab;
      });
    });
  });
})();
