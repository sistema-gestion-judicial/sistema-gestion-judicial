(function () {
  document.querySelectorAll('[data-auto-submit]').forEach(function (field) {
    field.addEventListener('change', function () {
      field.form.submit();
    });
  });
})();
