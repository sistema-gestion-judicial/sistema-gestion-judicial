(function () {
  document.querySelectorAll('.modal').forEach(function (modal) {
    document.body.appendChild(modal);
  });

  document.querySelectorAll('[data-auto-submit]').forEach(function (select) {
    select.addEventListener('change', function () {
      select.form.submit();
    });
  });

  const modal = document.querySelector('[data-open-on-load]');
  if (modal) {
    bootstrap.Modal.getOrCreateInstance(modal).show();
  }
})();
