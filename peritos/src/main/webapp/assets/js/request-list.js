(function () {
  document.querySelectorAll('[data-auto-submit]').forEach(function (select) {
    select.addEventListener('change', function () {
      select.form.submit();
    });
  });

  document.querySelectorAll('.list-filters input[type="search"]').forEach(function (input) {
    let timer = null;
    input.addEventListener('input', function () {
      clearTimeout(timer);
      timer = setTimeout(function () { input.form.submit(); }, 500);
    });
    input.addEventListener('search', function () {
      clearTimeout(timer);
      input.form.submit();
    });
    if (input.value) {
      input.focus();
      input.setSelectionRange(input.value.length, input.value.length);
    }
  });
})();
