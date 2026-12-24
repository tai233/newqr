(function () {
  document.querySelectorAll('form[data-confirm]').forEach(function (f) {
    f.addEventListener('submit', function (e) {
      if (f.dataset.upload) {
        if (f.querySelector('.shots.busy')) { window.alert(f.dataset.uploading); e.preventDefault(); return; }
        var missing = Array.prototype.some.call(f.querySelectorAll('.shots'), function (s) { return !s.querySelector('figure'); });
        if (missing) {
          f.querySelectorAll('.shots').forEach(function (s) {
            var d = s.closest('details');
            if (d && !s.querySelector('figure')) d.open = true;
          });
          window.alert(f.dataset.photoMissing); e.preventDefault(); return;
        }
      }
      if (!window.confirm(f.dataset.confirm)) { e.preventDefault(); return; }
      var b = f.querySelector('button[type=submit]');
      if (b) { setTimeout(function () { b.disabled = true; }, 0); }
    });
  });
  window.addEventListener('pageshow', function (e) {
    if (e.persisted) {
      document.querySelectorAll('form[data-confirm] button[type=submit]').forEach(function (b) { b.disabled = false; });
    }
  });

  var nowBtn = document.getElementById('btn-now');
  if (nowBtn) {
    nowBtn.addEventListener('click', function () {
      var d = new Date(), p = function (n) { return String(n).padStart(2, '0'); };
      document.getElementById(nowBtn.dataset.target).value =
        d.getFullYear() + '-' + p(d.getMonth() + 1) + '-' + p(d.getDate()) + 'T' + p(d.getHours()) + ':' + p(d.getMinutes());
    });
  }

  document.querySelectorAll('[data-copy]').forEach(function (btn) {
    btn.addEventListener('click', function () {
      var text = btn.dataset.copy;
      function done() {
        var old = btn.textContent;
        btn.textContent = btn.dataset.copied || 'OK';
        btn.classList.add('done');
        setTimeout(function () { btn.textContent = old; btn.classList.remove('done'); }, 1500);
      }
      function fallback() {
        var t = document.createElement('textarea');
        t.value = text; t.setAttribute('readonly', ''); t.className = 'sr';
        document.body.appendChild(t); t.select();
        try { if (document.execCommand('copy')) { done(); } } catch (err) { }
        document.body.removeChild(t);
      }
      if (navigator.clipboard && window.isSecureContext) {
        navigator.clipboard.writeText(text).then(done, fallback);
      } else { fallback(); }
    });
  });

  var qrSel = document.getElementById('qrName'), asSel = document.getElementById('assetCode');
  if (qrSel && asSel && qrSel.tagName === 'SELECT' && asSel.tagName === 'SELECT') {
    var syncAssets = function () {
      Array.prototype.forEach.call(asSel.options, function (o) {
        if (!o.value) return;
        var ok = o.dataset.andon === qrSel.value;
        o.disabled = !ok;
        o.hidden = !ok;
      });
      var cur = asSel.options[asSel.selectedIndex];
      if (cur && cur.value && cur.disabled) asSel.value = '';
    };
    qrSel.addEventListener('change', syncAssets);
    syncAssets();
  }

  var pw = document.querySelector('.pw-toggle');
  if (pw) {
    var input = document.getElementById(pw.getAttribute('aria-controls'));
    pw.addEventListener('click', function () {
      var show = input.type === 'password';
      input.type = show ? 'text' : 'password';
      pw.textContent = show ? pw.dataset.hide : pw.dataset.show;
      pw.setAttribute('aria-pressed', show ? 'true' : 'false');
    });
  }
  var lf = document.querySelector('form.login-form');
  if (lf) {
    lf.addEventListener('submit', function () {
      var b = lf.querySelector('button[type=submit]');
      if (b) { setTimeout(function () { b.disabled = true; }, 0); }
    });
    window.addEventListener('pageshow', function (e) {
      if (e.persisted) { var b = lf.querySelector('button[type=submit]'); if (b) b.disabled = false; }
    });
    var u = document.getElementById('username');
    if (u && window.matchMedia && window.matchMedia('(hover:hover) and (pointer:fine)').matches) { u.focus(); }
  }
})();

(function () {
  var form = document.querySelector('form[data-suggest]');
  var nameIn = document.getElementById('workerName');
  var codeIn = document.getElementById('empCode');
  if (!form || !nameIn || !codeIn || !window.fetch) return;
  var url = form.dataset.suggest;

  function attach(input) {
    var box = document.createElement('ul');
    box.className = 'sg';
    box.id = input.id + '-sg';
    box.setAttribute('role', 'listbox');
    box.hidden = true;
    input.parentNode.appendChild(box);
    input.setAttribute('role', 'combobox');
    input.setAttribute('aria-autocomplete', 'list');
    input.setAttribute('aria-controls', box.id);
    input.setAttribute('aria-expanded', 'false');

    var rows = [], active = -1, timer = null, seq = 0, ctrl = null;

    function close() {
      box.hidden = true;
      box.textContent = '';
      rows = []; active = -1;
      input.setAttribute('aria-expanded', 'false');
      input.removeAttribute('aria-activedescendant');
    }

    function setActive(i) {
      if (!rows.length) return;
      active = (i + rows.length) % rows.length;
      rows.forEach(function (r, k) {
        var on = k === active;
        r.el.classList.toggle('on', on);
        r.el.setAttribute('aria-selected', on ? 'true' : 'false');
        if (on) {
          input.setAttribute('aria-activedescendant', r.el.id);
          r.el.scrollIntoView({ block: 'nearest' });
        }
      });
    }

    function pick(item) {
      nameIn.value = item.name;
      codeIn.value = item.code;
      close();
      if (window.matchMedia && window.matchMedia('(pointer:coarse)').matches) input.blur();
    }

    function render(data) {
      box.textContent = '';
      rows = []; active = -1;
      if (!Array.isArray(data) || !data.length) { close(); return; }
      data.forEach(function (item, k) {
        var li = document.createElement('li');
        li.id = input.id + '-opt' + k;
        li.setAttribute('role', 'option');
        li.setAttribute('aria-selected', 'false');
        var n = document.createElement('span'); n.className = 'sg-n'; n.textContent = item.name;
        var c = document.createElement('span'); c.className = 'sg-c'; c.textContent = item.code;
        li.appendChild(n); li.appendChild(c);
        li.addEventListener('click', function () { pick(item); });
        li.addEventListener('mousemove', function () { if (active !== k) setActive(k); });
        box.appendChild(li);
        rows.push({ el: li, item: item });
      });
      box.hidden = false;
      input.setAttribute('aria-expanded', 'true');
    }

    function query() {
      var q = input.value.trim();
      if (!q) { seq++; close(); return; }
      var my = ++seq;
      if (ctrl) ctrl.abort();
      ctrl = window.AbortController ? new AbortController() : null;
      fetch(url + '?q=' + encodeURIComponent(q), {
        credentials: 'same-origin',
        headers: { 'Accept': 'application/json' },
        signal: ctrl ? ctrl.signal : undefined
      }).then(function (r) {
        if (!r.ok || (r.headers.get('content-type') || '').indexOf('json') < 0) throw new Error('bad');
        return r.json();
      }).then(function (data) {
        if (my === seq && document.activeElement === input) render(data);
      }).catch(function () {
        if (my === seq) close();
      });
    }

    input.addEventListener('input', function () {
      clearTimeout(timer);
      timer = setTimeout(query, 200);
    });
    input.addEventListener('keydown', function (e) {
      var open = !box.hidden && rows.length > 0;
      if (e.key === 'ArrowDown') {
        e.preventDefault();
        if (open) setActive(active + 1); else query();
      } else if (e.key === 'ArrowUp' && open) {
        e.preventDefault();
        setActive(active < 0 ? rows.length - 1 : active - 1);
      } else if (e.key === 'Enter' && open && active >= 0) {
        e.preventDefault();
        pick(rows[active].item);
      } else if (e.key === 'Escape' && open) {
        e.preventDefault();
        close();
      }
    });
    input.addEventListener('blur', function () {
      clearTimeout(timer);
      setTimeout(close, 150);
    });
    box.addEventListener('mousedown', function (e) { e.preventDefault(); });
  }

  attach(nameIn);
  attach(codeIn);
})();

(function () {
  var blocks = document.querySelectorAll('[data-show]');
  function refresh() {
    blocks.forEach(function (box) {
      var form = box.closest('form');
      var on = box.dataset.show.split('|').some(function (part) {
        var rule = part.split('='), field = form.elements[rule[0]];
        return !!field && (rule[1] === '*' ? field.value !== '' : field.value === rule[1]);
      });
      box.hidden = !on;
      box.querySelectorAll('input,textarea,select').forEach(function (i) { i.disabled = !on; });
    });
  }
  if (blocks.length) {
    document.addEventListener('change', refresh);
    window.addEventListener('pageshow', refresh);
    refresh();
  }

  var list = document.querySelector('.parts');
  if (!list) return;
  function renumber() {
    list.querySelectorAll('.part').forEach(function (row, n) {
      row.querySelectorAll('input').forEach(function (i) {
        i.name = i.name.replace(/\[\d+\]/, '[' + n + ']');
        i.id = i.name.replace(/[\[\].]/g, '');
      });
    });
  }
  function clear(row) { row.querySelectorAll('input').forEach(function (i) { i.value = ''; i.removeAttribute('value'); }); }
  document.querySelector('.part-add').addEventListener('click', function () {
    var rows = list.querySelectorAll('.part');
    if (rows.length >= 20) return;
    var row = rows[0].cloneNode(true);
    clear(row);
    list.appendChild(row);
    renumber();
  });
  list.addEventListener('click', function (e) {
    var del = e.target.closest('.part-del');
    if (!del) return;
    var row = del.closest('.part');
    if (list.querySelectorAll('.part').length > 1) row.remove(); else clear(row);
    renumber();
  });
})();

(function () {
  var form = document.querySelector('form[data-upload]');
  if (!form || !window.fetch) return;
  var queue = Promise.resolve();

  function send(url, data) {
    data.append('ft', form.elements.ft.value);
    return fetch(url, {
      method: 'POST', body: data, credentials: 'same-origin',
      headers: { 'X-CSRF-TOKEN': form.elements._csrf.value, 'Accept': 'application/json' }
    }).then(function (r) {
      return r.json().catch(function () { return {}; }).then(function (j) {
        if (!r.ok || !j.id) throw new Error(j.error || form.dataset.uploadFail);
        return j;
      });
    });
  }

  function shrink(file) {
    if (!window.createImageBitmap) return Promise.resolve(file);
    return createImageBitmap(file, { imageOrientation: 'from-image' }).then(function (bmp) {
      var s = Math.min(1, 1600 / Math.max(bmp.width, bmp.height));
      var c = document.createElement('canvas');
      c.width = Math.round(bmp.width * s);
      c.height = Math.round(bmp.height * s);
      c.getContext('2d').drawImage(bmp, 0, 0, c.width, c.height);
      return new Promise(function (ok) {
        c.toBlob(function (b) { ok(b || file); }, 'image/jpeg', 0.85);
      });
    }).catch(function () { return file; });
  }

  form.querySelectorAll('.shots').forEach(function (box) {
    var input = box.querySelector('input[type=file]'), thumbs = box.querySelector('.thumbs');
    var label = box.querySelector('.shot-add span'), err = box.querySelector('.shot-err');

    function fail(e) { err.textContent = e.message || form.dataset.uploadFail; err.hidden = false; }
    function busy(on) {
      box.classList.toggle('busy', on);
      input.disabled = on;
      label.textContent = on ? form.dataset.uploading : form.dataset.add;
    }

    input.addEventListener('change', function () {
      var file = input.files && input.files[0];
      if (!file) return;
      err.hidden = true;
      busy(true);
      queue = queue.then(function () { return shrink(file); }).then(function (blob) {
        var data = new FormData();
        data.append('phase', box.dataset.phase);
        data.append('file', blob, 'photo.jpg');
        return send(form.dataset.upload, data);
      }).then(function (j) {
        var fig = document.createElement('figure'), img = document.createElement('img'), del = document.createElement('button');
        fig.dataset.id = j.id;
        img.src = form.dataset.photos + j.id;
        img.alt = '';
        del.type = 'button';
        del.className = 'shot-del';
        del.textContent = '×';
        del.setAttribute('aria-label', form.dataset.remove);
        fig.appendChild(img);
        fig.appendChild(del);
        thumbs.appendChild(fig);
      }).catch(fail).then(function () { input.value = ''; busy(false); });
    });

    thumbs.addEventListener('click', function (e) {
      var del = e.target.closest('.shot-del');
      if (!del) return;
      var fig = del.closest('figure');
      del.disabled = true;
      err.hidden = true;
      send(form.dataset.upload + '/' + fig.dataset.id + '/delete', new FormData())
        .then(function () { fig.remove(); })
        .catch(function (x) { del.disabled = false; fail(x); });
    });
  });
})();

(function () {
  var form = document.querySelector('form[data-upload]');
  if (!form) return;
  var ft = form.elements.ft.value, key = 'rr:' + ft;

  if (window.history.replaceState) window.history.replaceState(null, '', '?ft=' + encodeURIComponent(ft));

  function fields() {
    return Array.prototype.filter.call(form.elements, function (el) {
      return el.name && el.name !== 'ft' && el.name !== '_csrf' && el.type !== 'file';
    });
  }
  function save() {
    var data = {};
    fields().forEach(function (el) {
      if (el.type === 'radio') { if (el.checked) data[el.name] = el.value; }
      else data[el.name] = el.value;
    });
    try { localStorage.setItem(key, JSON.stringify({ t: Date.now(), v: data })); } catch (e) { }
  }
  try {
    Object.keys(localStorage).forEach(function (k) {
      if (k.indexOf('rr:') === 0 && Date.now() - JSON.parse(localStorage.getItem(k)).t > 172800000) localStorage.removeItem(k);
    });
    var old = JSON.parse(localStorage.getItem(key));
    if (old) {
      var add = form.querySelector('.part-add');
      Object.keys(old.v).forEach(function (name) {
        var m = name.match(/^parts\[(\d+)\]/);
        while (m && add && form.querySelectorAll('.part').length <= +m[1] && +m[1] < 20) add.click();
      });
      fields().forEach(function (el) {
        var v = old.v[el.name];
        if (v === undefined) return;
        if (el.type === 'radio') el.checked = el.value === v; else el.value = v;
      });
    }
  } catch (e) { }

  var secs = form.querySelectorAll('details.sec');
  function mark() {
    secs.forEach(function (d) {
      var ok = Array.prototype.every.call(d.querySelectorAll('input,select,textarea'), function (el) {
        return el.disabled || el.validity.valid;
      }) && Array.prototype.every.call(d.querySelectorAll('.shots'), function (s) { return !!s.querySelector('figure'); });
      d.classList.toggle('done', ok);
    });
  }
  form.addEventListener('invalid', function (e) {
    for (var d = e.target.closest('details'); d; d = d.parentElement.closest('details')) d.open = true;
  }, true);
  form.addEventListener('click', function (e) {
    var btn = e.target.closest('.next');
    if (!btn) return;
    var d = btn.closest('details'), n = d.nextElementSibling;
    d.open = false;
    if (n && n.matches('details')) {
      n.open = true;
      n.scrollIntoView({ block: 'start' });
    }
  });
  function changed() {
    var replace = form.elements.actionType && form.elements.actionType.value === 'REPLACE';
    var first = form.querySelector('.part');
    if (first) first.querySelectorAll('input[name$=".name"],input[name$=".quantity"]').forEach(function (i) { i.required = replace; });
    save();
    mark();
  }
  document.addEventListener('input', changed);
  document.addEventListener('change', changed);
  document.addEventListener('click', changed);
  window.addEventListener('pagehide', save);
  new MutationObserver(mark).observe(form, { childList: true, subtree: true });
  form.dispatchEvent(new Event('change', { bubbles: true }));
})();

(function () {
  var items = document.querySelectorAll('input[name=faultType]');
  if (!items.length) return;
  function filter() {
    var form = items[0].form, cause = form.elements.causeId ? form.elements.causeId.value : '';
    items.forEach(function (i) {
      var box = i.closest('label'), c = box.getAttribute('data-cause');
      box.hidden = !!c && c !== cause;
      if (box.hidden && i.checked) i.checked = false;
    });
  }
  document.addEventListener('change', filter);
  window.addEventListener('pageshow', filter);
  filter();
})();
