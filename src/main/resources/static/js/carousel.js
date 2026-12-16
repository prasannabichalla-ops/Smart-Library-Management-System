/* Smart Library - recommendation carousel
   Smooth horizontal scrolling, snap-to-card, clear "selected" card, arrows, dots,
   keyboard arrows and mouse-drag. Borrowing itself is a normal form (handled by Java). */
(function () {
  'use strict';

  document.querySelectorAll('.carousel').forEach(function (root) {
    var track = root.querySelector('.carousel-track');
    var cards = Array.prototype.slice.call(root.querySelectorAll('.rec-card'));
    if (!track || cards.length === 0) return;

    var prev = root.querySelector('.carousel-btn.prev');
    var next = root.querySelector('.carousel-btn.next');
    var dotsBox = root.parentNode.querySelector('.carousel-dots');
    var details = root.parentNode.querySelectorAll('[data-detail-for]');
    var reduce = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    var selected = -1, dots = [];

    if (dotsBox) {
      cards.forEach(function (c, i) {
        var d = document.createElement('button');
        d.type = 'button';
        d.setAttribute('aria-label', 'Show book ' + (i + 1) + ' of ' + cards.length);
        d.addEventListener('click', function () { select(i, true); });
        dotsBox.appendChild(d);
        dots.push(d);
      });
    }

    function select(i, scroll) {
      i = Math.max(0, Math.min(cards.length - 1, i));
      if (i !== selected) {
        selected = i;
        cards.forEach(function (c, n) {
          var on = n === i;
          c.classList.toggle('is-selected', on);
          var pick = c.querySelector('.rec-pick');
          if (pick) pick.setAttribute('aria-pressed', on ? 'true' : 'false');
        });
        dots.forEach(function (d, n) { d.classList.toggle('is-active', n === i); });
        var id = cards[i].getAttribute('data-id');
        details.forEach(function (d) { d.hidden = d.getAttribute('data-detail-for') !== id; });
      }
      if (scroll) {
        var c = cards[i];
        var left = c.offsetLeft - (track.clientWidth - c.clientWidth) / 2;
        track.scrollTo({ left: left, behavior: reduce ? 'auto' : 'smooth' });
      }
      updateArrows();
    }

    function updateArrows() {
      if (prev) prev.disabled = track.scrollLeft <= 4;
      if (next) next.disabled = track.scrollLeft + track.clientWidth >= track.scrollWidth - 4;
    }

    // While the user scrolls, the card nearest the middle becomes the selected one.
    var ticking = false;
    track.addEventListener('scroll', function () {
      if (ticking) return;
      ticking = true;
      requestAnimationFrame(function () {
        var mid = track.scrollLeft + track.clientWidth / 2, best = 0, bestDist = Infinity;
        cards.forEach(function (c, n) {
          var dist = Math.abs(c.offsetLeft + c.clientWidth / 2 - mid);
          if (dist < bestDist) { bestDist = dist; best = n; }
        });
        select(best, false);
        ticking = false;
      });
    }, { passive: true });

    cards.forEach(function (c, i) {
      var pick = c.querySelector('.rec-pick');
      if (pick) pick.addEventListener('click', function () { select(i, true); });
    });
    if (prev) prev.addEventListener('click', function () { select(selected - 1, true); });
    if (next) next.addEventListener('click', function () { select(selected + 1, true); });

    track.addEventListener('keydown', function (e) {
      if (e.key === 'ArrowRight') { e.preventDefault(); select(selected + 1, true); }
      if (e.key === 'ArrowLeft') { e.preventDefault(); select(selected - 1, true); }
    });

    // Mouse drag to scroll (touch screens already scroll natively)
    var down = false, startX = 0, startLeft = 0, moved = false;
    track.addEventListener('pointerdown', function (e) {
      if (e.pointerType !== 'mouse' || e.target.closest('form, a')) return;
      down = true; moved = false; startX = e.clientX; startLeft = track.scrollLeft;
    });
    window.addEventListener('pointermove', function (e) {
      if (!down) return;
      var dx = e.clientX - startX;
      if (Math.abs(dx) > 5) { moved = true; track.style.scrollSnapType = 'none'; track.style.scrollBehavior = 'auto'; }
      if (moved) track.scrollLeft = startLeft - dx;
    });
    window.addEventListener('pointerup', function () {
      if (!down) return;
      down = false;
      track.style.scrollSnapType = ''; track.style.scrollBehavior = '';
      if (moved) { select(selected, true); }
    });
    track.addEventListener('click', function (e) { if (moved) { e.preventDefault(); e.stopPropagation(); moved = false; } }, true);

    select(0, false);
    window.addEventListener('resize', updateArrows);
  });
})();
