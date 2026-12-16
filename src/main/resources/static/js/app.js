/* Smart Library - shared interactions (no libraries needed) */
(function () {
  'use strict';

  var reduceMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  var body = document.body;

  /* ---------- Loading bar while moving between pages ---------- */
  var loader = document.createElement('div');
  loader.className = 'page-loader';
  loader.setAttribute('aria-hidden', 'true');
  body.appendChild(loader);

  function startLoading() {
    loader.classList.add('is-active');
  }
  window.addEventListener('pageshow', function () {
    // Coming back with the browser Back button: reset any "loading" look.
    loader.classList.remove('is-active');
    document.querySelectorAll('.btn.is-loading').forEach(function (b) {
      b.classList.remove('is-loading');
      b.removeAttribute('disabled');
    });
  });
  document.addEventListener('click', function (e) {
    var a = e.target.closest('a[href]');
    if (!a || e.defaultPrevented || e.metaKey || e.ctrlKey || e.shiftKey || a.target === '_blank') return;
    var url = new URL(a.href, location.href);
    if (url.origin === location.origin && !(url.pathname === location.pathname && url.hash) && !a.hasAttribute('download')) {
      startLoading();
    }
  });

  /* ---------- Show / hide password (eye button) ---------- */
  document.addEventListener('click', function (e) {
    var btn = e.target.closest('.pw-toggle');
    if (!btn) return;
    var input = btn.closest('.pw-field').querySelector('input');
    var show = input.type === 'password';
    var start = input.selectionStart, end = input.selectionEnd;
    input.type = show ? 'text' : 'password';          // the typed text is never cleared
    btn.setAttribute('aria-pressed', show ? 'true' : 'false');
    btn.setAttribute('aria-label', show ? 'Hide password' : 'Show password');
    input.focus();
    try { input.setSelectionRange(start, end); } catch (err) { /* some browsers do not allow this */ }
  });

  /* ---------- Mobile menu (top bar and admin sidebar) ---------- */
  function setNav(open) {
    body.classList.toggle('nav-open', open);
    document.querySelectorAll('.nav-toggle').forEach(function (t) { t.setAttribute('aria-expanded', open ? 'true' : 'false'); });
  }
  document.addEventListener('click', function (e) {
    if (e.target.closest('.nav-toggle')) { setNav(!body.classList.contains('nav-open')); }
    else if (e.target.closest('.side-backdrop')) { setNav(false); }
  });
  document.addEventListener('keydown', function (e) { if (e.key === 'Escape') setNav(false); });

  /* ---------- Closable messages ---------- */
  document.addEventListener('click', function (e) {
    var close = e.target.closest('.alert-close');
    if (close) { close.closest('.alert').remove(); }
  });
  document.querySelectorAll('.alert-success[data-autohide]').forEach(function (a) {
    setTimeout(function () { if (a.isConnected) { a.style.transition = 'opacity .5s'; a.style.opacity = '0'; setTimeout(function () { a.remove(); }, 500); } }, 8000);
  });

  /* ---------- Buttons show a spinner while a form is being sent ---------- */
  function markSubmitting(form) {
    startLoading();
    var btn = form.querySelector('button[type=submit], button:not([type])');
    if (btn) {
      btn.classList.add('is-loading');
      setTimeout(function () { btn.setAttribute('disabled', 'disabled'); }, 0);   // after the form data is collected
    }
  }
  document.addEventListener('submit', function (e) {
    var form = e.target;
    if (e.defaultPrevented || form.hasAttribute('data-confirm')) return;   // confirm forms are handled below
    markSubmitting(form);
  });

  /* ---------- Generic "Are you sure?" dialog ---------- */
  var confirmDialog = document.getElementById('confirmDialog');
  var pendingForm = null;
  if (confirmDialog) {
    document.addEventListener('submit', function (e) {
      var form = e.target;
      if (!form.hasAttribute('data-confirm')) return;
      e.preventDefault();
      pendingForm = form;
      confirmDialog.querySelector('[data-c-title]').textContent = form.getAttribute('data-confirm-title') || 'Are you sure?';
      confirmDialog.querySelector('[data-c-message]').textContent = form.getAttribute('data-confirm');
      confirmDialog.querySelector('[data-c-ok]').textContent = form.getAttribute('data-confirm-label') || 'Yes, continue';
      confirmDialog.showModal();
    });
    confirmDialog.addEventListener('click', function (e) {
      if (e.target.closest('[data-c-cancel]') || e.target === confirmDialog) { confirmDialog.close(); pendingForm = null; }
      if (e.target.closest('[data-c-ok]') && pendingForm) { var f = pendingForm; pendingForm = null; confirmDialog.close(); markSubmitting(f); f.submit(); }
    });
  }

  /* ---------- Remove-member dialog ---------- */
  var removeDialog = document.getElementById('removeMemberDialog');
  if (removeDialog) {
    var rForm = removeDialog.querySelector('form');
    document.addEventListener('click', function (e) {
      var btn = e.target.closest('.js-remove-member');
      if (!btn) return;
      var loans = parseInt(btn.getAttribute('data-loans') || '0', 10);
      var waits = parseInt(btn.getAttribute('data-waits') || '0', 10);
      rForm.querySelector('[name=memberId]').value = btn.getAttribute('data-id');   // the member's real database id
      removeDialog.querySelector('[data-r-name]').textContent = btn.getAttribute('data-name');
      var extra = removeDialog.querySelector('[data-r-extra]');
      var cb = removeDialog.querySelector('[name=returnBooks]');
      cb.checked = false;
      if (loans > 0) {
        extra.hidden = false;
        extra.querySelector('[data-r-loans]').textContent = loans + (loans === 1 ? ' borrowed book' : ' borrowed books');
      } else { extra.hidden = true; }
      removeDialog.querySelector('[data-r-waits]').hidden = waits === 0;
      removeDialog.showModal();
    });
    removeDialog.addEventListener('click', function (e) {
      if (e.target.closest('[data-r-cancel]') || e.target === removeDialog) removeDialog.close();
    });
    rForm.addEventListener('submit', function () { markSubmitting(rForm); });
  }

  /* ---------- Live table filter ---------- */
  document.querySelectorAll('[data-filter-table]').forEach(function (input) {
    var rows = document.querySelectorAll(input.getAttribute('data-filter-table') + ' tbody tr[data-search]');
    var emptyRow = document.querySelector(input.getAttribute('data-filter-table') + ' [data-empty-row]');
    input.addEventListener('input', function () {
      var q = input.value.trim().toLowerCase(), shown = 0;
      rows.forEach(function (r) {
        var hit = r.getAttribute('data-search').indexOf(q) !== -1;
        r.hidden = !hit; if (hit) shown++;
      });
      if (emptyRow) emptyRow.hidden = shown !== 0;
    });
  });

  /* ---------- Reveal on scroll ---------- */
  var reveals = document.querySelectorAll('.reveal');
  if ('IntersectionObserver' in window && !reduceMotion) {
    var io = new IntersectionObserver(function (entries) {
      entries.forEach(function (en) { if (en.isIntersecting) { en.target.classList.add('is-visible'); io.unobserve(en.target); } });
    }, { threshold: 0.12 });
    reveals.forEach(function (el) { io.observe(el); });
  } else {
    reveals.forEach(function (el) { el.classList.add('is-visible'); });
  }

  /* ---------- Gentle mouse parallax for floating books ---------- */
  if (!reduceMotion && window.matchMedia('(hover: hover)').matches) {
    document.querySelectorAll('[data-parallax]').forEach(function (zone) {
      var raf = null;
      zone.addEventListener('mousemove', function (e) {
        if (raf) return;
        raf = requestAnimationFrame(function () {
          var r = zone.getBoundingClientRect();
          zone.style.setProperty('--mx', ((e.clientX - r.left) / r.width - 0.5).toFixed(3));
          zone.style.setProperty('--my', ((e.clientY - r.top) / r.height - 0.5).toFixed(3));
          raf = null;
        });
      });
      zone.addEventListener('mouseleave', function () { zone.style.setProperty('--mx', 0); zone.style.setProperty('--my', 0); });
    });
  }

  /* ---------- Landing page: top bar gets a solid background after scrolling ---------- */
  var tb = document.querySelector('.topbar.is-transparent');
  if (tb) {
    var onScroll = function () {
      var solid = window.scrollY > 40;
      tb.style.position = 'fixed';
      tb.style.background = solid ? 'rgba(11,26,59,.94)' : 'transparent';
      tb.style.backdropFilter = solid ? 'blur(12px)' : 'none';
    };
    window.addEventListener('scroll', onScroll, { passive: true });
    onScroll();
  }
})();
