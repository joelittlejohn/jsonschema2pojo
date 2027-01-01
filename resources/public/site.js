(function () {
  'use strict';

  var INVALID_CLASS_NAME = /[^0-9a-zA-Z_$]/;
  var INVALID_PACKAGE_NAME = /[^0-9a-zA-Z_$.]/;
  var SETTINGS_KEY = 'formData';
  var THEME_KEY = 'theme';

  var EDITOR_MODES = {
    jsonschema: { name: 'javascript', json: true },
    json: { name: 'javascript', json: true },
    yamlschema: 'yaml',
    yaml: 'yaml'
  };

  var form, schemaTextArea, editor, alertArea, downloadLink;

  // name=value pairs joined with '&'; spaces become %20 so the result is compatible with decodeURIComponent
  function serializeForm(includeSchema) {
    schemaTextArea.value = editor.getValue();
    var pairs = [];
    new FormData(form).forEach(function (value, name) {
      if (includeSchema || name !== 'schema') {
        pairs.push(name + '=' + encodeURIComponent(value));
      }
    });
    return pairs.join('&');
  }

  // Settings used to be kept in a cookie in the same format, so fall back to that for returning visitors
  function readSavedSettings() {
    var saved = null;
    try {
      saved = localStorage.getItem(SETTINGS_KEY);
    } catch (e) {
      // storage is unavailable, carry on without saved settings
    }
    if (!saved) {
      var cookie = document.cookie.split('; ').filter(function (c) {
        return c.indexOf(SETTINGS_KEY + '=') === 0;
      })[0];
      if (cookie) {
        // the old page wrongly started on YAML Schema and saved that, so the source type is not carried over
        saved = decodeURIComponent(cookie.substring(SETTINGS_KEY.length + 1)).split('&').filter(function (pair) {
          return pair.indexOf('sourcetype=') !== 0;
        }).join('&');
      }
    }
    return saved;
  }

  function saveSettings() {
    try {
      localStorage.setItem(SETTINGS_KEY, serializeForm(false));
    } catch (e) {
      // storage is unavailable, the settings just won't be remembered
    }
  }

  function restoreSettings() {
    var saved = readSavedSettings();
    if (!saved) {
      return;
    }

    form.querySelectorAll('input[type="checkbox"]').forEach(function (checkbox) {
      checkbox.checked = false;
    });

    saved.split('&').forEach(function (pair) {
      var separator = pair.indexOf('=');
      var name = pair.substring(0, separator);
      var value = decodeURIComponent(pair.substring(separator + 1));
      if (name === 'schema') {
        return;
      }
      form.querySelectorAll('[name="' + name + '"]').forEach(function (input) {
        if (input.type === 'radio') {
          input.checked = (input.value === value);
        } else if (input.type === 'checkbox') {
          input.checked = true;
        } else {
          input.value = value;
        }
      });
    });
  }

  function validateOnInput(input, invalidPattern) {
    input.addEventListener('input', function () {
      input.classList.toggle('is-invalid', !input.value || invalidPattern.test(input.value));
    });
  }

  function clearAlerts() {
    alertArea.textContent = '';
  }

  function showError(message) {
    var alert = document.createElement('div');
    alert.className = 'alert alert-danger alert-dismissible fade show mt-3 mb-0';
    alert.setAttribute('role', 'alert');

    var title = document.createElement('strong');
    title.textContent = "There's a problem: ";
    alert.appendChild(title);
    alert.appendChild(document.createTextNode(message));

    var close = document.createElement('button');
    close.type = 'button';
    close.className = 'btn-close';
    close.setAttribute('data-bs-dismiss', 'alert');
    close.setAttribute('aria-label', 'Close');
    alert.appendChild(close);

    alertArea.appendChild(alert);
  }

  function setLoading(button, loading) {
    button.disabled = loading;
    button.querySelector('.spinner-border').classList.toggle('d-none', !loading);
  }

  // Posts the form and passes the response text to onSuccess; failures are shown as an alert
  function generate(path, button, onSuccess) {
    setLoading(button, true);
    clearAlerts();
    downloadLink.classList.add('d-none');
    saveSettings();

    fetch(path, {
      method: 'POST',
      headers: { 'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8' },
      body: serializeForm(true)
    }).then(function (response) {
      return response.text().then(function (text) {
        if (!response.ok) {
          throw new Error(text || ('The server responded with status ' + response.status));
        }
        onSuccess(text);
      });
    }).catch(function (error) {
      showError(error.message);
    }).then(function () {
      setLoading(button, false);
    });
  }

  function initForm() {
    form = document.getElementById('form');
    schemaTextArea = document.getElementById('schema');
    alertArea = document.getElementById('alert-area');
    downloadLink = document.getElementById('download-zip-link');

    var classNameInput = document.getElementById('classname');
    var previewButton = document.getElementById('preview-button');
    var zipButton = document.getElementById('zip-button');
    var previewOutput = document.getElementById('preview');
    var previewModal = document.getElementById('preview-modal');
    var copyButton = document.getElementById('copy-button');

    restoreSettings();

    validateOnInput(document.getElementById('targetpackage'), INVALID_PACKAGE_NAME);
    validateOnInput(classNameInput, INVALID_CLASS_NAME);

    editor = CodeMirror.fromTextArea(schemaTextArea, {
      mode: EDITOR_MODES[form.elements.sourcetype.value],
      lineNumbers: true,
      matchBrackets: true
    });
    editor.on('change', function () {
      downloadLink.classList.add('d-none');
    });

    form.querySelectorAll('[name="sourcetype"]').forEach(function (radio) {
      radio.addEventListener('change', function () {
        editor.setOption('mode', EDITOR_MODES[radio.value]);
      });
    });

    form.addEventListener('submit', function (e) {
      e.preventDefault();
    });

    zipButton.addEventListener('click', function () {
      generate('generator', zipButton, function (base64Zip) {
        var fileName = classNameInput.value + '-sources.zip';
        downloadLink.href = 'data:application/zip;base64,' + base64Zip;
        downloadLink.download = fileName;
        downloadLink.textContent = fileName;
        downloadLink.classList.remove('d-none');
      });
    });

    previewButton.addEventListener('click', function () {
      generate('generator/preview', previewButton, function (javaSource) {
        CodeMirror.runMode(javaSource, 'text/x-java', previewOutput, { indentUnit: 4 });
        bootstrap.Modal.getOrCreateInstance(previewModal).show();
      });
    });

    copyButton.addEventListener('click', function () {
      navigator.clipboard.writeText(previewOutput.textContent).then(function () {
        var label = copyButton.querySelector('.copy-label');
        label.textContent = 'Copied';
        setTimeout(function () {
          label.textContent = 'Copy to clipboard';
        }, 1500);
      });
    });
  }

  function initThemeToggle() {
    document.getElementById('theme-toggle').addEventListener('click', function () {
      var root = document.documentElement;
      var theme = root.getAttribute('data-bs-theme') === 'dark' ? 'light' : 'dark';
      root.setAttribute('data-bs-theme', theme);
      try {
        localStorage.setItem(THEME_KEY, theme);
      } catch (e) {
        // storage is unavailable, the choice just won't be remembered
      }
    });
  }

  // Shows the repository's star count beside the Star button; if GitHub can't be reached the button simply has no count
  function initStarCount() {
    var STARS_KEY = 'stars';
    var countElement = document.getElementById('star-count');

    function show(count) {
      countElement.textContent = Number(count).toLocaleString('en-US');
      countElement.classList.remove('d-none');
    }

    var cached = null;
    try {
      cached = sessionStorage.getItem(STARS_KEY);
    } catch (e) {
      // storage is unavailable, ask GitHub each time
    }
    if (cached) {
      show(cached);
      return;
    }

    fetch('https://api.github.com/repos/joelittlejohn/jsonschema2pojo', {
      headers: { 'Accept': 'application/vnd.github+json' }
    }).then(function (response) {
      return response.ok ? response.json() : Promise.reject(new Error('GitHub responded with status ' + response.status));
    }).then(function (repository) {
      if (typeof repository.stargazers_count === 'number') {
        show(repository.stargazers_count);
        try {
          sessionStorage.setItem(STARS_KEY, String(repository.stargazers_count));
        } catch (e) {
          // storage is unavailable, the count just won't be cached
        }
      }
    }).catch(function () {
      // leave the button without a count
    });
  }

  // The reference HTML is pasted from the rendered wiki, so headings get their ids, the contents list is built and
  // the wiki's own links and tables are adapted here instead of by editing the pasted HTML
  function initReference() {
    var content = document.querySelector('.reference-content');
    var toc = document.getElementById('reference-toc');

    function idFor(text) {
      return 'ref-' + text.toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '');
    }

    content.querySelectorAll('h2, h3').forEach(function (heading) {
      heading.id = idFor(heading.textContent);
      if (heading.tagName === 'H2') {
        var group = document.createElement('div');
        group.className = 'toc-heading';
        group.textContent = heading.textContent;
        toc.appendChild(group);
      } else {
        var link = document.createElement('a');
        link.className = 'nav-link';
        link.href = '#' + heading.id;
        link.textContent = heading.textContent;
        toc.appendChild(link);
      }
    });

    content.querySelectorAll('a[href^="Reference#"]').forEach(function (link) {
      link.setAttribute('href', '#' + idFor(link.getAttribute('href').replace(/^Reference#(wiki-)?/, '')));
    });

    content.querySelectorAll('table').forEach(function (table) {
      table.classList.add('table', 'table-sm', 'table-bordered', 'w-auto');
      var wrapper = document.createElement('div');
      wrapper.className = 'table-responsive';
      table.parentNode.insertBefore(wrapper, table);
      wrapper.appendChild(table);
    });

    new bootstrap.ScrollSpy(document.body, { target: '#reference-toc', rootMargin: '0px 0px -70%' });
  }

  document.addEventListener('DOMContentLoaded', function () {
    initForm();
    initThemeToggle();
    initStarCount();
    initReference();
  });
})();
