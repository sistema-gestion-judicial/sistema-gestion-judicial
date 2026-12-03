(function () {
  document.querySelectorAll('[data-open-on-load]').forEach(function (modal) {
    bootstrap.Modal.getOrCreateInstance(modal).show();
  });

  const form = document.getElementById('reportForm');
  if (!form) {
    return;
  }
  const action = document.getElementById('reportAction');
  const sendModal = document.getElementById('sendReportModal');
  let confirmed = false;

  form.addEventListener('submit', function (event) {
    const button = event.submitter;
    const wanted = button && button.dataset.reportAction ? button.dataset.reportAction : 'draft';
    action.value = wanted;
    if (wanted === 'send' && !confirmed) {
      event.preventDefault();
      bootstrap.Modal.getOrCreateInstance(sendModal).show();
      return;
    }
    form.querySelectorAll('[data-report-action]').forEach(function (item) { item.disabled = true; });
  });

  document.getElementById('sendReportAccept').addEventListener('click', function () {
    confirmed = true;
    action.value = 'send';
    bootstrap.Modal.getOrCreateInstance(sendModal).hide();
    form.requestSubmit(form.querySelector('[data-report-action="send"]'));
  });

  const input = document.getElementById('evidence');
  const zone = input.closest('.upload-zone');
  const list = document.getElementById('selectedEvidence');

  function showFiles() {
    list.replaceChildren();
    Array.from(input.files).forEach(function (file) {
      const item = document.createElement('li');
      const icon = document.createElement('i');
      icon.className = 'bi bi-file-earmark-pdf';
      icon.setAttribute('aria-hidden', 'true');
      const name = document.createElement('span');
      name.textContent = file.name;
      const size = document.createElement('small');
      size.textContent = (file.size / (1024 * 1024)).toFixed(1) + ' MB';
      item.append(icon, name, size);
      list.append(item);
    });
  }

  input.addEventListener('change', showFiles);

  ['dragenter', 'dragover'].forEach(function (type) {
    zone.addEventListener(type, function (event) {
      event.preventDefault();
      zone.classList.add('is-dragging');
    });
  });

  ['dragleave', 'drop'].forEach(function (type) {
    zone.addEventListener(type, function (event) {
      event.preventDefault();
      zone.classList.remove('is-dragging');
    });
  });

  zone.addEventListener('drop', function (event) {
    const files = new DataTransfer();
    Array.from(input.files).concat(Array.from(event.dataTransfer.files)).forEach(function (file) {
      files.items.add(file);
    });
    input.files = files.files;
    showFiles();
  });
})();
