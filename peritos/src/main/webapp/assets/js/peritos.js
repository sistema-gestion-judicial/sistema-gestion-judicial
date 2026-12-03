(function () {
  document.querySelectorAll('.modal').forEach(function (modal) {
    document.body.appendChild(modal);
  });

  const passwordModal = document.getElementById('passwordModal');
  if (passwordModal && passwordModal.dataset.autoOpen === 'true') {
    bootstrap.Modal.getOrCreateInstance(passwordModal).show();
  }

  // On small screens each table row is shown as a card, so every cell needs the name of its column.
  document.querySelectorAll('table.table-mor').forEach(function (table) {
    const headers = Array.from(table.querySelectorAll('thead th')).map(function (th) {
      return th.textContent.trim();
    });
    table.querySelectorAll('tbody tr').forEach(function (row) {
      Array.from(row.children).forEach(function (cell, index) {
        if (!cell.hasAttribute('colspan') && headers[index]) {
          cell.dataset.label = headers[index];
        }
      });
    });
  });

  document.querySelectorAll('.toast').forEach(function (toast) {
    bootstrap.Toast.getOrCreateInstance(toast).show();
  });

  const modal = document.getElementById('confirmModal');
  let onAccept = null;

  window.peritosConfirm = function (options) {
    if (!modal) {
      options.accept();
      return;
    }
    document.getElementById('confirmTitle').textContent = options.title;
    document.getElementById('confirmText').textContent = options.text;
    document.getElementById('confirmCancel').textContent = options.cancelText;
    const accept = document.getElementById('confirmAccept');
    accept.textContent = options.acceptText;
    accept.classList.toggle('btn-danger-mor', Boolean(options.danger));
    accept.classList.toggle('btn-primary', !options.danger);
    onAccept = options.accept;
    bootstrap.Modal.getOrCreateInstance(modal).show();
  };

  if (modal) {
    document.getElementById('confirmAccept').addEventListener('click', function () {
      const accept = onAccept;
      onAccept = null;
      bootstrap.Modal.getOrCreateInstance(modal).hide();
      if (accept) {
        accept();
      }
    });
  }
})();
