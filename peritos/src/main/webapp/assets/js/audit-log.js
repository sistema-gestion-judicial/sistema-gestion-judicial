(function () {
  document.querySelectorAll('[data-auto-submit]').forEach(function (select) {
    select.addEventListener('change', function () {
      select.form.submit();
    });
  });

  document.querySelectorAll('input[type="search"]').forEach(function (input) {
    input.addEventListener('search', function () {
      input.form.submit();
    });
  });
})();
