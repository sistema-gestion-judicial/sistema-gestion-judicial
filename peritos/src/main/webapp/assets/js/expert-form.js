(function () {
  const subjectsButton = document.getElementById('subjectsButton');
  const subjectBoxes = document.querySelectorAll('input[name="subjects"]');

  function showSubjects() {
    const labels = Array.from(subjectBoxes)
      .filter(function (box) { return box.checked; })
      .map(function (box) { return box.dataset.label; });
    subjectsButton.textContent = labels.length ? labels.join(', ') : subjectsButton.dataset.placeholder;
    subjectsButton.classList.toggle('has-value', labels.length > 0);
  }

  subjectBoxes.forEach(function (box) { box.addEventListener('change', showSubjects); });
  showSubjects();

  // Each document slot holds one PDF: choosing or dropping a file replaces the one selected before.
  document.querySelectorAll('.upload-zone').forEach(function (zone) {
    const input = zone.querySelector('input[type="file"]');
    const list = document.getElementById(input.dataset.fileList);

    function showFile() {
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

    input.addEventListener('change', showFile);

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
      const dropped = event.dataTransfer.files[0];
      if (!dropped) {
        return;
      }
      const files = new DataTransfer();
      files.items.add(dropped);
      input.files = files.files;
      showFile();
    });
  });
})();

(function () {
  const expiry = document.getElementById('certificationExpiry');
  const state = document.getElementById('expiryState');
  if (!expiry || !state) {
    return;
  }

  function showState() {
    if (!expiry.value) {
      state.hidden = true;
      return;
    }
    const parts = expiry.value.split('-');
    const date = new Date(Number(parts[0]), Number(parts[1]) - 1, Number(parts[2]));
    const today = new Date();
    today.setHours(0, 0, 0, 0);
    const text = parts[2] + '/' + parts[1] + '/' + parts[0];
    const valid = date >= today;
    state.textContent = valid ? state.dataset.valid.replace('{date}', text) : state.dataset.expired.replace('{date}', text);
    state.classList.toggle('is-valid', valid);
    state.classList.toggle('is-expired', !valid);
    state.hidden = false;
  }

  expiry.addEventListener('change', showState);
  expiry.addEventListener('input', showState);
  showState();
})();

window.expertSuggest = (function () {
  function plain(text) {
    return text.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase();
  }

  function highlight(item, text, query) {
    const folded = Array.from(text).map(plain).join('');
    const at = query ? folded.indexOf(plain(query)) : -1;
    if (at < 0) {
      item.textContent = text;
      return;
    }
    const mark = document.createElement('mark');
    mark.textContent = text.slice(at, at + query.length);
    item.append(text.slice(0, at), mark, text.slice(at + query.length));
  }

  function attach(input, list, provider, emptyText) {
    let options = [];
    let active = -1;

    function close() {
      list.hidden = true;
      input.setAttribute('aria-expanded', 'false');
      active = -1;
    }

    function choose(value) {
      input.value = value;
      close();
      input.dispatchEvent(new Event('change', { bubbles: true }));
    }

    function mark() {
      Array.from(list.children).forEach(function (item, index) {
        item.classList.toggle('is-active', index === active);
        item.setAttribute('aria-selected', index === active ? 'true' : 'false');
      });
      if (active >= 0 && list.children[active]) {
        list.children[active].scrollIntoView({ block: 'nearest' });
      }
    }

    function render() {
      const found = provider(input.value);
      options = found.values;
      list.replaceChildren();
      active = -1;
      if (!found.show) {
        close();
        return;
      }
      if (!options.length) {
        if (!emptyText) {
          close();
          return;
        }
        const item = document.createElement('li');
        item.className = 'suggest-empty';
        item.textContent = emptyText;
        list.append(item);
      }
      options.forEach(function (value, index) {
        const item = document.createElement('li');
        item.className = 'suggest-option';
        item.setAttribute('role', 'option');
        item.id = list.id + '-' + index;
        highlight(item, value, found.highlight);
        item.addEventListener('mousedown', function (event) {
          event.preventDefault();
          choose(value);
        });
        list.append(item);
      });
      list.hidden = false;
      input.setAttribute('aria-expanded', 'true');
    }

    input.addEventListener('input', render);
    input.addEventListener('focus', render);
    input.addEventListener('click', function () {
      if (list.hidden) {
        render();
      }
    });
    input.addEventListener('blur', close);
    input.addEventListener('keydown', function (event) {
      if (list.hidden || !options.length) {
        return;
      }
      if (event.key === 'ArrowDown') {
        event.preventDefault();
        active = (active + 1) % options.length;
        mark();
      } else if (event.key === 'ArrowUp') {
        event.preventDefault();
        active = (active - 1 + options.length) % options.length;
        mark();
      } else if ((event.key === 'Enter' || event.key === 'Tab') && active >= 0) {
        event.preventDefault();
        choose(options[active]);
      } else if (event.key === 'Escape') {
        close();
      }
    });
  }

  return { attach: attach, plain: plain };
})();

(function () {
  const input = document.getElementById('specialty');
  const list = document.getElementById('specialtyOptions');
  if (!input || !list) {
    return;
  }
  const names = JSON.parse(input.dataset.options || '[]');
  const plain = window.expertSuggest.plain;
  const folded = names.map(function (name) {
    return { name: name, text: plain(name), words: plain(name).split(/[\s,-]+/) };
  });

  function inOrder(text, query) {
    for (let start = text.indexOf(query[0]); start >= 0; start = text.indexOf(query[0], start + 1)) {
      let at = start;
      let found = true;
      for (const letter of query) {
        at = text.indexOf(letter, at);
        if (at < 0 || at - start > query.length * 2) {
          found = false;
          break;
        }
        at++;
      }
      if (found) {
        return true;
      }
    }
    return false;
  }

  function score(entry, query, terms) {
    if (entry.text === query) {
      return 100;
    }
    if (entry.text.startsWith(query)) {
      return 80;
    }
    if (entry.words.some(function (word) { return word.startsWith(query); })) {
      return 60;
    }
    if (entry.text.includes(query)) {
      return 40;
    }
    if (terms.length > 1 && terms.every(function (term) {
      return entry.words.some(function (word) { return word.startsWith(term); });
    })) {
      return 30;
    }
    if (query.length >= 3 && inOrder(entry.text, query.replace(/\s+/g, ''))) {
      return 10;
    }
    return 0;
  }

  window.expertSuggest.attach(input, list, function (value) {
    const query = plain(value.trim());
    if (!query) {
      return { show: true, values: names, highlight: '' };
    }
    const terms = query.split(/\s+/);
    const scored = folded
      .map(function (entry) { return { entry: entry, score: score(entry, query, terms) }; })
      .filter(function (result) { return result.score > 0; });
    const clear = scored.some(function (result) { return result.score >= 30; });
    const values = scored
      .filter(function (result) { return !clear || result.score >= 30; })
      .sort(function (a, b) {
        return b.score - a.score || a.entry.name.length - b.entry.name.length || a.entry.name.localeCompare(b.entry.name);
      })
      .map(function (result) { return result.entry.name; });
    const exact = values.length === 1 && plain(values[0]) === query;
    return { show: !exact, values: values, highlight: value.trim() };
  }, input.dataset.empty);

  input.addEventListener('blur', function () {
    const typed = plain(input.value.trim());
    const match = folded.find(function (entry) { return entry.text === typed; });
    if (match) {
      input.value = match.name;
    }
  });
})();

(function () {
  const input = document.getElementById('email');
  const list = document.getElementById('emailOptions');
  if (!input || !list) {
    return;
  }
  const domains = input.dataset.domains.split(',');

  window.expertSuggest.attach(input, list, function (value) {
    const at = value.indexOf('@');
    if (at < 1 || value.indexOf('@', at + 1) >= 0) {
      return { show: false, values: [] };
    }
    const user = value.slice(0, at).trim();
    const typed = value.slice(at + 1).trim().toLowerCase();
    const values = domains
      .filter(function (domain) { return domain.startsWith(typed) && domain !== typed; })
      .map(function (domain) { return user + '@' + domain; });
    return { show: values.length > 0, values: values, highlight: '' };
  });
})();

(function () {
  const rules = {
    letters: /[^\p{L} ]/gu,
    digits: /[^0-9]/g,
    phone: /[^0-9-]/g
  };

  function phoneFormat(value) {
    const digits = value.replace(/[^0-9]/g, '').slice(0, 10);
    const parts = [digits.slice(0, 3), digits.slice(3, 6), digits.slice(6)].filter(Boolean);
    return parts.join('-');
  }

  document.querySelectorAll('[data-only]').forEach(function (input) {
    const rule = rules[input.dataset.only];
    const feedback = input.closest('[class*="col-"]').querySelector('.invalid-feedback');
    const original = feedback ? feedback.textContent : '';
    let timer = null;

    function warn() {
      input.classList.add('is-invalid');
      if (feedback) {
        feedback.textContent = input.dataset.message;
        feedback.classList.add('d-block');
      }
      clearTimeout(timer);
      timer = setTimeout(function () {
        if (!original) {
          input.classList.remove('is-invalid');
        }
        if (feedback) {
          feedback.textContent = original;
          feedback.classList.toggle('d-block', original !== '');
        }
      }, 2500);
    }

    input.addEventListener('input', function () {
      const cleaned = input.value.replace(rule, '');
      if (cleaned !== input.value) {
        warn();
      }
      if (input.dataset.only === 'phone') {
        const digitsBefore = input.value.slice(0, input.selectionStart).replace(/[^0-9]/g, '').length;
        input.value = phoneFormat(cleaned);
        let caret = 0;
        for (let seen = 0; caret < input.value.length && seen < digitsBefore; caret++) {
          if (/[0-9]/.test(input.value[caret])) {
            seen++;
          }
        }
        input.setSelectionRange(caret, caret);
        return;
      }
      if (cleaned !== input.value) {
        const caret = input.selectionStart - (input.value.length - cleaned.length);
        input.value = cleaned;
        input.setSelectionRange(Math.max(caret, 0), Math.max(caret, 0));
      }
    });

    if (input.dataset.only === 'phone' && input.value) {
      input.value = phoneFormat(input.value);
    }
  });
})();

(function () {
  const form = document.getElementById('expertForm');
  if (!form) {
    return;
  }
  let dirty = false;
  let leaving = false;

  form.addEventListener('input', function () { dirty = true; });
  form.addEventListener('change', function () { dirty = true; });
  document.addEventListener('submit', function () { leaving = true; });

  document.addEventListener('click', function (event) {
    const link = event.target.closest('a[href]');
    if (!dirty || !link || link.target === '_blank' || link.getAttribute('href').startsWith('#')) {
      return;
    }
    event.preventDefault();
    window.peritosConfirm({
      title: form.dataset.leaveTitle,
      text: form.dataset.leaveText,
      cancelText: form.dataset.leaveCancel,
      acceptText: form.dataset.leaveAccept,
      danger: true,
      accept: function () {
        leaving = true;
        window.location.href = link.href;
      }
    });
  });

  document.querySelectorAll('form[data-confirm]').forEach(function (confirmed) {
    confirmed.addEventListener('submit', function (event) {
      if (confirmed.dataset.confirmed === 'true') {
        return;
      }
      event.preventDefault();
      event.stopPropagation();
      window.peritosConfirm({
        title: confirmed.dataset.confirmTitle,
        text: confirmed.dataset.confirmText,
        cancelText: confirmed.dataset.confirmCancel,
        acceptText: confirmed.dataset.confirmAccept,
        accept: function () {
          confirmed.dataset.confirmed = 'true';
          leaving = true;
          confirmed.submit();
        }
      });
    });
  });

  document.querySelectorAll('[data-open-on-load]').forEach(function (modal) {
    bootstrap.Modal.getOrCreateInstance(modal).show();
  });

  window.addEventListener('beforeunload', function (event) {
    if (dirty && !leaving) {
      event.preventDefault();
      event.returnValue = '';
    }
  });
})();
