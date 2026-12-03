(function () {
  document.querySelectorAll('[data-open-on-load]').forEach(function (modal) {
    bootstrap.Modal.getOrCreateInstance(modal).show();
  });
})();
