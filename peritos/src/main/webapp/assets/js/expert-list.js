(function () {
  document.querySelectorAll('.modal').forEach(function (modal) {
    document.body.appendChild(modal);
  });

  document.querySelectorAll('[data-auto-submit]').forEach(function (select) {
    select.addEventListener('change', function () {
      select.form.submit();
    });
  });

  const statusModal = document.getElementById('statusModal');
  if (statusModal) {
    statusModal.addEventListener('show.bs.modal', function (event) {
      const trigger = event.relatedTarget;
      if (!trigger) {
        return;
      }
      const deactivate = trigger.dataset.expertActive === 'true';
      const mode = deactivate ? 'deactivate' : 'activate';
      statusModal.querySelector('input[name="id"]').value = trigger.dataset.expertId;
      statusModal.querySelector('input[name="active"]').value = deactivate ? 'false' : 'true';
      statusModal.querySelectorAll('[data-when]').forEach(function (text) {
        text.hidden = text.dataset.when !== mode;
      });
      statusModal.querySelectorAll('[data-expert-name]').forEach(function (name) {
        name.textContent = trigger.dataset.expertName;
      });
      statusModal.querySelectorAll('[data-text-deactivate]').forEach(function (element) {
        element.textContent = deactivate ? element.dataset.textDeactivate : element.dataset.textActivate;
      });
      const cases = Number(trigger.dataset.expertCases || 0);
      const warning = statusModal.querySelector('[data-cases-warning]');
      warning.hidden = !deactivate || cases === 0;
      warning.querySelector('[data-expert-cases]').textContent = cases === 1 ? '1 caso activo' : cases + ' casos activos';
      const submit = statusModal.querySelector('button[type="submit"]');
      submit.classList.toggle('btn-danger-mor', deactivate);
      submit.classList.toggle('btn-primary', !deactivate);
      const reason = statusModal.querySelector('textarea');
      reason.value = '';
      reason.classList.remove('is-invalid');
      statusModal.querySelector('.form-label').classList.remove('is-invalid');
    });
  }

  document.querySelectorAll('[data-open-on-load]').forEach(function (modal) {
    bootstrap.Modal.getOrCreateInstance(modal).show();
  });
})();
