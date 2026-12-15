document.addEventListener("DOMContentLoaded", () => {
  const prefersReducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
  const isFinePointer = window.matchMedia("(pointer: fine)").matches;

  if (isFinePointer && !prefersReducedMotion) {
    document.body.classList.add("has-pointer");
  }

  // --------------------------------------------------------------------------
  // 1. Fluid Cursor Spotlight + Card Lighting / 3D Tilt + Magnetic Buttons
  // --------------------------------------------------------------------------
  const stage = document.getElementById("heroStage");
  const stageInner = document.getElementById("heroStageInner");

  if (isFinePointer && !prefersReducedMotion) {
    let targetX = window.innerWidth * 0.5;
    let targetY = window.innerHeight * 0.35;
    let currentX = targetX;
    let currentY = targetY;
    let rafActive = false;

    const tickSpotlight = () => {
      currentX += (targetX - currentX) * 0.1;
      currentY += (targetY - currentY) * 0.1;
      document.documentElement.style.setProperty("--spot-x", `${currentX.toFixed(1)}px`);
      document.documentElement.style.setProperty("--spot-y", `${currentY.toFixed(1)}px`);

      if (Math.abs(targetX - currentX) > 0.3 || Math.abs(targetY - currentY) > 0.3) {
        requestAnimationFrame(tickSpotlight);
      } else {
        rafActive = false;
      }
    };

    window.addEventListener("mousemove", (e) => {
      targetX = e.clientX;
      targetY = e.clientY;
      if (!rafActive) {
        rafActive = true;
        requestAnimationFrame(tickSpotlight);
      }
    }, { passive: true });

    // Hero 3D Stage Tilt
    if (stage && stageInner) {
      stage.addEventListener("mousemove", (e) => {
        const rect = stage.getBoundingClientRect();
        const x = (e.clientX - rect.left) / rect.width - 0.5;
        const y = (e.clientY - rect.top) / rect.height - 0.5;
        stageInner.style.transform = `rotateY(${(x * 14).toFixed(2)}deg) rotateX(${(-y * 12).toFixed(2)}deg)`;
      });
      stage.addEventListener("mouseleave", () => {
        stageInner.style.transform = "rotateY(0deg) rotateX(0deg)";
      });
    }

    // Interactive Card Lighting & Restrained 3D Tilt
    function attachCardInteractions(cards) {
      cards.forEach((card) => {
        if (card.dataset.cardBound) return;
        card.dataset.cardBound = "1";
        card.addEventListener("mousemove", (e) => {
          const rect = card.getBoundingClientRect();
          const px = e.clientX - rect.left;
          const py = e.clientY - rect.top;
          card.style.setProperty("--mx", `${px.toFixed(1)}px`);
          card.style.setProperty("--my", `${py.toFixed(1)}px`);

          const rx = ((py / rect.height) - 0.5) * -5;
          const ry = ((px / rect.width) - 0.5) * 5;
          card.style.transform = `perspective(900px) rotateX(${rx.toFixed(2)}deg) rotateY(${ry.toFixed(2)}deg) translateY(-2px)`;
        });
        card.addEventListener("mouseleave", () => {
          card.style.transform = "";
        });
      });
    }

    attachCardInteractions(document.querySelectorAll(".interactive-card"));
    window.__attachAtveynCardInteractions = attachCardInteractions;

    // Magnetic Primary Buttons
    document.querySelectorAll(".btn-magnetic").forEach((btn) => {
      btn.addEventListener("mousemove", (e) => {
        const rect = btn.getBoundingClientRect();
        const dx = (e.clientX - rect.left - rect.width / 2) * 0.22;
        const dy = (e.clientY - rect.top - rect.height / 2) * 0.22;
        btn.style.transform = `translate3d(${dx.toFixed(1)}px, ${dy.toFixed(1)}px, 0)`;
      });
      btn.addEventListener("mouseleave", () => {
        btn.style.transform = "";
      });
    });
  }

  // Animated Number Counter Helper
  function animateValue(el, toVal, suffix = "%", decimals = 1, duration = 340) {
    if (!el) return;
    if (prefersReducedMotion) {
      el.textContent = `${toVal.toFixed(decimals)}${suffix}`;
      return;
    }
    const fromVal = parseFloat(el.dataset.numVal ?? toVal);
    el.dataset.numVal = toVal;
    const start = performance.now();

    function step(now) {
      const t = Math.min(1, (now - start) / duration);
      const eased = 1 - Math.pow(1 - t, 3);
      const val = fromVal + (toVal - fromVal) * eased;
      el.textContent = `${val.toFixed(decimals)}${suffix}`;
      if (t < 1) requestAnimationFrame(step);
    }
    requestAnimationFrame(step);
  }

  // --------------------------------------------------------------------------
  // 2. Interactive Home Phone Demo (Dot-Matrix Gauge + Pause Mode)
  // --------------------------------------------------------------------------
  const pctEl = document.getElementById("demoPct");
  const dotRingEl = document.getElementById("demoDotRing");
  const badgeEl = document.getElementById("demoStatusBadge");
  const totalEl = document.getElementById("demoTotal");
  const presentEl = document.getElementById("demoPresent");
  const absentEl = document.getElementById("demoAbsent");
  const pendingEl = document.getElementById("demoPending");
  const pauseBtnEl = document.getElementById("demoPauseBtn");
  const streakTextEl = document.getElementById("demoStreakText");
  const demoBtns = document.querySelectorAll("[data-demo-status]");

  let currentDemoStatus = "present";
  let isDemoPaused = false;

  // Build 2 concentric dot-matrix rings (outer 28 dots, inner 20 dots)
  const OUTER_DOTS = 28;
  const INNER_DOTS = 20;
  const outerNodes = [];
  const innerNodes = [];

  if (dotRingEl) {
    const svgNS = "http://www.w3.org/2000/svg";
    const createRingDots = (count, radius, dotR, targetArr) => {
      for (let i = 0; i < count; i++) {
        const angle = ((i / count) * 360 - 90) * (Math.PI / 180);
        const cx = (48 + Math.cos(angle) * radius).toFixed(2);
        const cy = (48 + Math.sin(angle) * radius).toFixed(2);
        const dot = document.createElementNS(svgNS, "circle");
        dot.setAttribute("cx", cx);
        dot.setAttribute("cy", cy);
        dot.setAttribute("r", String(dotR));
        dot.setAttribute("class", "dot-node");
        dotRingEl.appendChild(dot);
        targetArr.push(dot);
      }
    };
    createRingDots(OUTER_DOTS, 41, 2.2, outerNodes);
    createRingDots(INNER_DOTS, 32, 1.8, innerNodes);
  }

  function updateHeroDemo(status) {
    currentDemoStatus = status;
    let present = 11;
    let absent = 1;
    const pending = 0;

    if (status === "present") present += 1;
    else if (status === "absent") absent += 1;

    const total = present + absent;
    const pct = total > 0 ? (present / total) * 100 : 100;

    animateValue(pctEl, pct, "%", 1);
    if (totalEl) totalEl.textContent = total;
    if (presentEl) presentEl.textContent = present;
    if (absentEl) absentEl.textContent = absent;
    if (pendingEl) pendingEl.textContent = pending;
    if (streakTextEl) {
      streakTextEl.textContent = isDemoPaused ? "PAUSED (4d)" : status === "absent" ? "0 DAY STREAK" : "4 DAY STREAK";
    }

    const activeColor = isDemoPaused ? "#F59E0B" : pct >= 75 ? "#B5F36D" : "#EF4444";
    const activeOuter = Math.round((pct / 100) * OUTER_DOTS);
    const activeInner = Math.round((pct / 100) * INNER_DOTS);

    outerNodes.forEach((dot, idx) => {
      const lit = idx < activeOuter;
      dot.setAttribute("fill", lit ? activeColor : "#1E2430");
      dot.style.opacity = lit ? (isDemoPaused ? "0.7" : "1") : "0.55";
    });
    innerNodes.forEach((dot, idx) => {
      const lit = idx < activeInner;
      dot.setAttribute("fill", lit ? activeColor : "#1A1E29");
      dot.style.opacity = lit ? (isDemoPaused ? "0.45" : "0.65") : "0.4";
    });

    if (badgeEl) {
      if (isDemoPaused) {
        badgeEl.textContent = "• PAUSED";
        badgeEl.className = "mini-badge";
        badgeEl.style.color = "#F59E0B";
        badgeEl.style.borderColor = "rgba(245, 158, 11, 0.4)";
        badgeEl.style.background = "rgba(245, 158, 11, 0.14)";
      } else {
        badgeEl.style.color = "";
        badgeEl.style.borderColor = "";
        badgeEl.style.background = "";
        if (pct >= 75) {
          badgeEl.textContent = "• ON TRACK";
          badgeEl.className = "mini-badge";
        } else {
          badgeEl.textContent = "• SHORTAGE";
          badgeEl.className = "mini-badge red";
        }
      }
    }

    demoBtns.forEach((btn) => {
      const val = btn.getAttribute("data-demo-status");
      btn.className = "ui-btn";
      if (val === status) {
        if (val === "present") btn.classList.add("active-green");
        if (val === "absent") btn.classList.add("active-red");
        if (val === "cancel") btn.style.color = "#fff";
      } else {
        btn.style.color = "";
      }
    });
  }

  if (pauseBtnEl) {
    pauseBtnEl.addEventListener("click", () => {
      isDemoPaused = !isDemoPaused;
      pauseBtnEl.classList.toggle("paused", isDemoPaused);
      pauseBtnEl.setAttribute("aria-pressed", String(isDemoPaused));
      pauseBtnEl.textContent = isDemoPaused ? "▶ Resume" : "⏸ Pause";
      updateHeroDemo(currentDemoStatus);
    });
  }

  demoBtns.forEach((btn) => {
    btn.addEventListener("click", () => {
      updateHeroDemo(btn.getAttribute("data-demo-status"));
    });
  });

  updateHeroDemo("present");

  // --------------------------------------------------------------------------
  // 3. Interactive What-If Simulator inside Quick Look Analytics Card
  // --------------------------------------------------------------------------
  let attendNext = 3;
  let missNext = 0;
  const basePresent = 18;
  const baseTotal = 24;

  const attendCountEl = document.getElementById("simAttendCount");
  const missCountEl = document.getElementById("simMissCount");
  const simPctEl = document.getElementById("simResultPct");
  const simBoxEl = document.getElementById("simResultBox");

  function updateSimulator() {
    if (attendCountEl) attendCountEl.textContent = attendNext;
    if (missCountEl) missCountEl.textContent = missNext;
    const newTotal = baseTotal + attendNext + missNext;
    const newPct = newTotal > 0 ? ((basePresent + attendNext) / newTotal) * 100 : 0;

    if (simPctEl) {
      animateValue(simPctEl, newPct, "%", 1, 260);
      simPctEl.style.color = newPct >= 75 ? "#B5F36D" : "#EF4444";
    }
    if (simBoxEl) {
      simBoxEl.style.borderColor = newPct >= 75 ? "rgba(181, 243, 109, 0.36)" : "rgba(239, 68, 68, 0.4)";
      simBoxEl.style.background = newPct >= 75 ? "rgba(181, 243, 109, 0.12)" : "rgba(239, 68, 68, 0.14)";
    }
  }

  document.querySelectorAll("[data-sim]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const action = btn.getAttribute("data-sim");
      if (action === "attend-inc") attendNext = Math.min(20, attendNext + 1);
      if (action === "attend-dec") attendNext = Math.max(0, attendNext - 1);
      if (action === "miss-inc") missNext = Math.min(20, missNext + 1);
      if (action === "miss-dec") missNext = Math.max(0, missNext - 1);
      updateSimulator();
    });
  });

  updateSimulator();

  // --------------------------------------------------------------------------
  // 4. Interactive Theme Studio Preview (Quick Look Card 4) + Scroll Progress
  // --------------------------------------------------------------------------
  const themeFrame = document.getElementById("themePreviewFrame");
  const themeLabel = document.getElementById("themePreviewLabel");
  const tsLiveStage = document.getElementById("tsLiveStage");
  const tsDotRing = document.getElementById("tsDotRing");
  const themeSwatches = document.querySelectorAll("[data-theme-preview]");
  const tsModeBtns = document.querySelectorAll("[data-ts-mode]");

  const TS_ACCENTS = {
    lime: { name: "Kalo Lime", accent: "#B5F36D" },
    rose: { name: "Pulse Rose", accent: "#FF3B6B" },
    cyan: { name: "Cyber Cyan", accent: "#22D3EE" },
    violet: { name: "Violet Indigo", accent: "#8B5CF6" }
  };

  let tsState = { accent: "lime", mode: "dark" };

  if (tsDotRing) {
    const svgNS = "http://www.w3.org/2000/svg";
    const addRing = (count, radius, dotR, pct) => {
      const litCount = Math.round((pct / 100) * count);
      for (let i = 0; i < count; i++) {
        const angle = ((i / count) * 360 - 90) * (Math.PI / 180);
        const cx = (38 + Math.cos(angle) * radius).toFixed(2);
        const cy = (38 + Math.sin(angle) * radius).toFixed(2);
        const c = document.createElementNS(svgNS, "circle");
        c.setAttribute("cx", cx);
        c.setAttribute("cy", cy);
        c.setAttribute("r", String(dotR));
        c.setAttribute("fill", i < litCount ? "var(--ts-accent)" : "var(--ts-muted)");
        c.setAttribute("opacity", i < litCount ? (radius > 28 ? "1" : "0.65") : "0.22");
        tsDotRing.appendChild(c);
      }
    };
    addRing(26, 32, 1.9, 79.9);
    addRing(18, 25, 1.5, 79.9);
  }

  const tsModeCaption = document.getElementById("tsModeCaption");

  function syncThemeStudio() {
    const cfg = TS_ACCENTS[tsState.accent] || TS_ACCENTS.lime;
    if (tsLiveStage) {
      tsLiveStage.setAttribute("data-ts-accent", tsState.accent);
      tsLiveStage.setAttribute("data-ts-mode", tsState.mode);
    }
    if (themeFrame) {
      themeFrame.style.setProperty("--tp-accent", cfg.accent);
    }
    if (themeLabel) {
      const modeTitle = tsState.mode === "light" ? "Light" : "Dark";
      themeLabel.textContent = `${cfg.name} • ${modeTitle}`;
    }
    if (tsModeCaption) {
      tsModeCaption.textContent = tsState.mode === "light" ? "03B • LIGHT MODE" : "03B • DARK MODE";
    }
  }

  themeSwatches.forEach((btn) => {
    btn.addEventListener("click", () => {
      const key = btn.getAttribute("data-theme-preview");
      if (!TS_ACCENTS[key]) return;
      tsState.accent = key;
      themeSwatches.forEach((s) => s.classList.remove("active"));
      btn.classList.add("active");
      syncThemeStudio();
    });
  });

  tsModeBtns.forEach((btn) => {
    btn.addEventListener("click", () => {
      const mode = btn.getAttribute("data-ts-mode");
      if (!mode) return;
      tsState.mode = mode;
      tsModeBtns.forEach((b) => b.classList.remove("active"));
      btn.classList.add("active");
      syncThemeStudio();
    });
  });

  syncThemeStudio();

  const scrollProgressEl = document.getElementById("scrollProgress");
  if (scrollProgressEl) {
    window.addEventListener("scroll", () => {
      const maxScroll = document.documentElement.scrollHeight - window.innerHeight;
      const pct = maxScroll > 0 ? Math.min(100, (window.scrollY / maxScroll) * 100) : 0;
      scrollProgressEl.style.width = `${pct.toFixed(1)}%`;
    }, { passive: true });
  }

  // --------------------------------------------------------------------------
  // 5. Latest Alpha Pre-release Fetcher (Download Chooser)
  // --------------------------------------------------------------------------
  const alphaBtn = document.getElementById("alphaDownloadBtn");
  const alphaDesc = document.getElementById("alphaDownloadDesc");
  if (alphaBtn) {
    fetch("https://api.github.com/repos/simplyyrosan/Atveyn/releases?per_page=10", {
      headers: { Accept: "application/vnd.github+json" }
    })
      .then((res) => (res.ok ? res.json() : null))
      .then((releases) => {
        if (!Array.isArray(releases)) return;
        const pre = releases.find((r) => r && r.prerelease && !r.draft);
        if (!pre) return;
        const apkAsset = (pre.assets || []).find((a) => (a.name || "").endsWith(".apk"));
        if (apkAsset && apkAsset.browser_download_url) {
          alphaBtn.href = apkAsset.browser_download_url;
          alphaBtn.textContent = `Download ${pre.tag_name}`;
        } else if (pre.html_url) {
          alphaBtn.href = pre.html_url;
          alphaBtn.textContent = `View ${pre.tag_name}`;
        }
        if (alphaDesc) {
          alphaDesc.textContent = `Latest alpha test build (${pre.tag_name}) — single universal APK for testing upcoming features on phones & emulators.`;
        }
      })
      .catch(() => {});
  }

  // --------------------------------------------------------------------------
  // 6. FAQ Accordion (Accessible)
  // --------------------------------------------------------------------------
  document.querySelectorAll(".faq-q").forEach((btn) => {
    btn.addEventListener("click", () => {
      const item = btn.parentElement;
      const isOpen = item.classList.toggle("open");
      btn.setAttribute("aria-expanded", String(isOpen));
    });
  });

  // --------------------------------------------------------------------------
  // 5. Scroll Reveal & Nav Scrollspy
  // --------------------------------------------------------------------------
  const revealObserver = new IntersectionObserver(
    (entries) => {
      entries.forEach((entry) => {
        if (entry.isIntersecting) {
          entry.target.classList.add("visible");
          revealObserver.unobserve(entry.target);
        }
      });
    },
    { threshold: 0.1 }
  );

  document.querySelectorAll(".reveal").forEach((el, idx) => {
    if (!el.style.getPropertyValue("--stagger")) {
      el.style.setProperty("--stagger", idx % 3);
    }
    revealObserver.observe(el);
  });

  const navLinks = Array.from(document.querySelectorAll(".nav-links a[href^='#']"));
  const sectionMap = navLinks
    .map((a) => ({ link: a, section: document.querySelector(a.getAttribute("href")) }))
    .filter((x) => x.section);

  if (sectionMap.length > 0) {
    const spyObserver = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            navLinks.forEach((l) => l.classList.remove("active"));
            const active = sectionMap.find((x) => x.section === entry.target);
            if (active) active.link.classList.add("active");
          }
        });
      },
      { rootMargin: "-35% 0px -55% 0px" }
    );
    sectionMap.forEach((x) => spyObserver.observe(x.section));
  }
});

// ============================================================================
// Community Timetable Presets Explorer, Weekly Preview, Deep Link & Upload
// ============================================================================
(() => {
  const PRESET_REPO = "simplyyrosan/atveyn-preset";
  const RAW_BASE = `https://raw.githubusercontent.com/${PRESET_REPO}/main`;
  // Cloudflare Worker relay for 1-click anonymous preset uploads (no GitHub account needed)
  const PRESET_UPLOAD_ENDPOINT = "https://atveyn-preset-relay.atveyn-presets.workers.dev";
  const DAY_NAMES = {
    1: "Monday",
    2: "Tuesday",
    3: "Wednesday",
    4: "Thursday",
    5: "Friday",
    6: "Saturday",
    7: "Sunday"
  };

  const gridEl = document.getElementById("presetsGrid");
  const statusEl = document.getElementById("presetsStatus");
  const searchEl = document.getElementById("presetSearchInput");
  const refreshBtn = document.getElementById("refreshPresetsBtn");

  const previewModal = document.getElementById("presetPreviewModal");
  const previewTitle = document.getElementById("previewModalTitle");
  const previewMeta = document.getElementById("previewModalMeta");
  const previewGrid = document.getElementById("previewModalGrid");
  const previewApplyBtn = document.getElementById("previewApplyAppBtn");
  const previewDownloadBtn = document.getElementById("previewDownloadJsonBtn");
  const closePreviewBtn = document.getElementById("closePreviewModalBtn");

  const uploadModal = document.getElementById("uploadPresetModal");
  const openUploadBtn = document.getElementById("openUploadPresetBtn");
  const closeUploadBtn = document.getElementById("closeUploadModalBtn");
  const upName = document.getElementById("upName");
  const upInstitution = document.getElementById("upInstitution");
  const upSemester = document.getElementById("upSemester");
  const upAuthor = document.getElementById("upAuthor");
  const upFile = document.getElementById("upFileInput");
  const upJson = document.getElementById("upJsonInput");
  const upMsg = document.getElementById("upValidationMsg");
  const upLivePreview = document.getElementById("upLivePreview");
  const upDownloadCleanBtn = document.getElementById("upDownloadCleanBtn");
  const upSubmitBtn = document.getElementById("upSubmitGitHubBtn");

  if (!gridEl) return;

  let allPresets = [];
  const presetCache = new Map();

  function format12h(hhmm) {
    const [hStr, mStr] = (hhmm || "09:00").split(":");
    let h = parseInt(hStr, 10);
    const suffix = h >= 12 ? "PM" : "AM";
    if (h === 0) h = 12;
    else if (h > 12) h -= 12;
    return `${h}:${mStr} ${suffix}`;
  }

  function escapeHtml(str) {
    return String(str || "")
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;");
  }

  function buildWeeklyGridHtml(preset) {
    const subMap = new Map((preset.subjects || []).map((s) => [s.id, s]));
    const byDay = new Map();
    for (const e of preset.timetableEntries || []) {
      if (!byDay.has(e.dayOfWeek)) byDay.set(e.dayOfWeek, []);
      byDay.get(e.dayOfWeek).push(e);
    }
    const days = Array.from(byDay.keys()).sort((a, b) => a - b);
    if (days.length === 0) {
      return '<div style="color:var(--text-muted);font-size:0.86rem;">No valid timetable slots found.</div>';
    }
    return days
      .map((day) => {
        const slots = byDay
          .get(day)
          .slice()
          .sort((a, b) => a.startTime.localeCompare(b.startTime))
          .map((slot) => {
            const sub = subMap.get(slot.subjectId) || { name: "Subject", code: "", colorHex: "#B5F36D" };
            const label = sub.code ? `${sub.name} (${sub.code})` : sub.name;
            const room = slot.room ? ` &bull; ${escapeHtml(slot.room)}` : "";
            return `
              <div class="slot-chip" style="border-left-color:${escapeHtml(sub.colorHex || "#B5F36D")}">
                <div class="slot-sub">${escapeHtml(label)}</div>
                <div class="slot-time">${format12h(slot.startTime)} &ndash; ${format12h(slot.endTime)}${room}</div>
              </div>
            `;
          })
          .join("");
        return `
          <div class="day-col">
            <div class="day-col-title">${DAY_NAMES[day] || "Day " + day}</div>
            ${slots}
          </div>
        `;
      })
      .join("");
  }

  function deepLinkFor(rawUrl, name) {
    return `atveyn://preset?url=${encodeURIComponent(rawUrl)}&name=${encodeURIComponent(name || "Preset")}`;
  }

  async function fetchGitHubJson(relPath) {
    const apiUrl = `https://api.github.com/repos/${PRESET_REPO}/contents/${relPath}?ref=main&t=${Date.now()}`;
    try {
      const apiRes = await fetch(apiUrl, {
        headers: { "Accept": "application/vnd.github.raw+json" },
        cache: "no-store"
      });
      if (apiRes.ok) return await apiRes.json();
    } catch (_) {
      // Fallback to raw CDN below
    }
    const rawRes = await fetch(`${RAW_BASE}/${relPath}?t=${Date.now()}`, { cache: "no-store" });
    if (!rawRes.ok) throw new Error(`HTTP ${rawRes.status}`);
    return await rawRes.json();
  }

  async function fetchFullPreset(item) {
    if (presetCache.has(item.id)) return presetCache.get(item.id);
    const data = await fetchGitHubJson(item.file);
    presetCache.set(item.id, data);
    return data;
  }

  async function openPreviewModal(item) {
    const rawUrl = `${RAW_BASE}/${item.file}`;
    previewTitle.textContent = item.name;
    previewMeta.textContent = `${item.institution} • ${item.semester} • by ${item.author}`;
    previewGrid.innerHTML = '<div style="color:var(--text-muted);">Loading weekly schedule...</div>';
    previewApplyBtn.href = deepLinkFor(rawUrl, item.name);
    previewDownloadBtn.href = rawUrl;
    previewDownloadBtn.setAttribute("download", `${item.id}.json`);
    previewModal.classList.add("open");

    try {
      const full = await fetchFullPreset(item);
      previewGrid.innerHTML = buildWeeklyGridHtml(full);
    } catch (err) {
      previewGrid.innerHTML = `<div style="color:var(--red);">Failed to load preset details: ${escapeHtml(err.message)}</div>`;
    }
  }

  function renderPresets(filterText = "") {
    const q = filterText.trim().toLowerCase();
    const filtered = allPresets.filter((p) =>
      `${p.name} ${p.institution} ${p.semester} ${p.author}`.toLowerCase().includes(q)
    );

    if (filtered.length === 0) {
      gridEl.innerHTML = '<div style="color:var(--text-muted); padding: 16px 0;">No presets match your search yet. Be the first to upload one!</div>';
      return;
    }

    gridEl.innerHTML = filtered
      .map((p) => {
        const rawUrl = `${RAW_BASE}/${p.file}`;
        const applyHref = deepLinkFor(rawUrl, p.name);
        return `
          <article class="preset-card interactive-card">
            <div>
              <h3 style="font-size:1.12rem; font-weight:700; margin-bottom:4px;">${escapeHtml(p.name)}</h3>
              <div style="color:var(--text-muted); font-size:0.88rem;">${escapeHtml(p.institution)} &bull; ${escapeHtml(p.semester)}</div>
              <div class="preset-meta">
                <span class="preset-tag violet">${p.subjectCount || 0} Subjects</span>
                <span class="preset-tag">${p.slotCount || 0} Classes/wk</span>
                <span class="preset-tag">by ${escapeHtml(p.author || "community")}</span>
              </div>
            </div>
            <div class="preset-actions">
              <button class="btn btn-glass" data-preview-id="${escapeHtml(p.id)}" style="padding: 10px 14px; font-size: 0.86rem;">Preview</button>
              <a class="btn btn-primary" href="${applyHref}" style="padding: 10px 14px; font-size: 0.86rem;">Apply Preset</a>
            </div>
          </article>
        `;
      })
      .join("");

    if (window.__attachAtveynCardInteractions) {
      window.__attachAtveynCardInteractions(gridEl.querySelectorAll(".interactive-card"));
    }

    gridEl.querySelectorAll("[data-preview-id]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const item = allPresets.find((x) => x.id === btn.getAttribute("data-preview-id"));
        if (item) openPreviewModal(item);
      });
    });
  }

  async function loadPresets() {
    statusEl.textContent = `Loading presets from ${PRESET_REPO}...`;
    try {
      const data = await fetchGitHubJson("index.json");
      allPresets = Array.isArray(data.presets) ? data.presets : [];
      statusEl.textContent = `${allPresets.length} verified timetable preset(s) available`;
      renderPresets(searchEl ? searchEl.value : "");

      if (window.location.hash.startsWith("#preset=")) {
        const targetId = decodeURIComponent(window.location.hash.replace("#preset=", ""));
        const match = allPresets.find((p) => p.id === targetId);
        if (match) openPreviewModal(match);
      }
    } catch (err) {
      statusEl.textContent = `Could not load presets (${err.message}).`;
    }
  }

  if (searchEl) searchEl.addEventListener("input", () => renderPresets(searchEl.value));
  if (refreshBtn) refreshBtn.addEventListener("click", loadPresets);
  if (closePreviewBtn) closePreviewBtn.addEventListener("click", () => previewModal.classList.remove("open"));
  if (previewModal) {
    previewModal.addEventListener("click", (e) => {
      if (e.target === previewModal) previewModal.classList.remove("open");
    });
  }

  function sanitizePresetObject(raw) {
    if (!raw || !Array.isArray(raw.subjects) || !Array.isArray(raw.timetableEntries)) {
      throw new Error("JSON must contain 'subjects' and 'timetableEntries' arrays.");
    }
    const timeRegex = /^([01]\d|2[0-3]):[0-5]\d$/;
    const subjects = raw.subjects
      .filter((s) => s && String(s.name || "").trim())
      .map((s, idx) => ({
        id: Number.isInteger(s.id) ? s.id : idx + 1,
        name: String(s.name).trim(),
        code: String(s.code || "").trim(),
        colorHex: /^#[0-9A-Fa-f]{6}$/.test(String(s.colorHex || "")) ? s.colorHex : "#B5F36D",
        targetThreshold: Number(s.targetThreshold) >= 1 && Number(s.targetThreshold) <= 100 ? Number(s.targetThreshold) : 75.0
      }));
    const validIds = new Set(subjects.map((s) => s.id));
    const entries = raw.timetableEntries
      .filter((e) => e && validIds.has(Number(e.subjectId)) && Number(e.dayOfWeek) >= 1 && Number(e.dayOfWeek) <= 7 && timeRegex.test(String(e.startTime || "")) && timeRegex.test(String(e.endTime || "")))
      .map((e) => ({
        subjectId: Number(e.subjectId),
        dayOfWeek: Number(e.dayOfWeek),
        startTime: String(e.startTime).trim(),
        endTime: String(e.endTime).trim(),
        room: String(e.room || "").trim()
      }));

    if (subjects.length === 0 || entries.length === 0) {
      throw new Error("Preset must have at least 1 valid subject and 1 valid timetable slot.");
    }

    return {
      schemaVersion: 1,
      type: "atveyn-timetable-preset",
      name: (upName.value || raw.name || "My Timetable Preset").trim(),
      institution: (upInstitution.value || raw.institution || "College / University").trim(),
      semester: (upSemester.value || raw.semester || "Semester").trim(),
      author: (upAuthor.value || raw.author || "community").trim(),
      subjects,
      timetableEntries: entries
    };
  }

  function validateUploadInput() {
    const txt = (upJson.value || "").trim();
    if (!txt) {
      upMsg.textContent = "";
      upLivePreview.innerHTML = "";
      return null;
    }
    try {
      const parsed = JSON.parse(txt);
      const clean = sanitizePresetObject(parsed);
      upMsg.style.color = "var(--accent)";
      upMsg.textContent = `✓ Valid preset: ${clean.subjects.length} subjects, ${clean.timetableEntries.length} weekly classes (attendance logs excluded).`;
      upLivePreview.innerHTML = buildWeeklyGridHtml(clean);
      return clean;
    } catch (err) {
      upMsg.style.color = "var(--red)";
      upMsg.textContent = `✕ ${err.message}`;
      upLivePreview.innerHTML = "";
      return null;
    }
  }

  if (openUploadBtn) openUploadBtn.addEventListener("click", () => uploadModal.classList.add("open"));
  if (closeUploadBtn) closeUploadBtn.addEventListener("click", () => uploadModal.classList.remove("open"));
  if (uploadModal) {
    uploadModal.addEventListener("click", (e) => {
      if (e.target === uploadModal) uploadModal.classList.remove("open");
    });
  }
  if (upJson) upJson.addEventListener("input", validateUploadInput);
  [upName, upInstitution, upSemester, upAuthor].forEach((el) => {
    if (el) el.addEventListener("input", validateUploadInput);
  });

  if (upFile) {
    upFile.addEventListener("change", (e) => {
      const file = e.target.files[0];
      if (!file) return;
      const reader = new FileReader();
      reader.onload = () => {
        upJson.value = reader.result;
        validateUploadInput();
      };
      reader.readAsText(file);
    });
  }

  if (upDownloadCleanBtn) {
    upDownloadCleanBtn.addEventListener("click", () => {
      const clean = validateUploadInput();
      if (!clean) return;
      const blob = new Blob([JSON.stringify(clean, null, 2)], { type: "application/json" });
      const url = URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = "atveyn_preset.json";
      a.click();
      URL.revokeObjectURL(url);
    });
  }

  if (upSubmitBtn) {
    upSubmitBtn.addEventListener("click", async () => {
      const clean = validateUploadInput();
      if (!clean) {
        upMsg.style.color = "var(--red)";
        upMsg.textContent = "Please paste or upload a valid Atveyn preset JSON first.";
        return;
      }

      if (PRESET_UPLOAD_ENDPOINT) {
        upSubmitBtn.disabled = true;
        upSubmitBtn.textContent = "Uploading...";
        try {
          const resp = await fetch(PRESET_UPLOAD_ENDPOINT, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(clean)
          });
          const resData = await resp.json().catch(() => ({}));
          if (!resp.ok) throw new Error(resData.error || `Upload failed (HTTP ${resp.status})`);
          const prevCount = allPresets.length;
          upMsg.style.color = "var(--accent)";
          upMsg.textContent = "✓ Uploaded! Publishing preset (~15s)...";
          setTimeout(() => {
            uploadModal.classList.remove("open");
            let attempts = 0;
            const poll = setInterval(async () => {
              attempts++;
              await loadPresets();
              if (allPresets.length > prevCount || attempts >= 6) {
                clearInterval(poll);
              }
            }, 4000);
          }, 1500);
        } catch (err) {
          upMsg.style.color = "var(--red)";
          upMsg.textContent = `✕ ${err.message}`;
        } finally {
          upSubmitBtn.disabled = false;
          upSubmitBtn.textContent = "Upload Preset";
        }
        return;
      }

      const title = `[Preset] ${clean.institution} - ${clean.name}`;
      const body = [
        `### Timetable Preset Submission`,
        `- **Name:** ${clean.name}`,
        `- **Institution:** ${clean.institution}`,
        `- **Semester:** ${clean.semester}`,
        `- **Author:** ${clean.author}`,
        ``,
        "```json",
        JSON.stringify(clean),
        "```"
      ].join("\n");

      const fullIssueUrl = `https://github.com/${PRESET_REPO}/issues/new?labels=preset-submission&title=${encodeURIComponent(title)}&body=${encodeURIComponent(body)}`;

      if (fullIssueUrl.length <= 1800) {
        window.open(fullIssueUrl, "_blank", "noopener,noreferrer");
      } else {
        try {
          await navigator.clipboard.writeText(body);
          upMsg.style.color = "var(--accent)";
          upMsg.textContent = "✓ Preset JSON copied to clipboard! Paste it into the GitHub Issue box that opened and tap Submit.";
        } catch (_) {
          upMsg.style.color = "var(--amber)";
          upMsg.textContent = "Copy your JSON above and paste it inside a ```json block in the GitHub Issue.";
        }
        const shortIssueUrl = `https://github.com/${PRESET_REPO}/issues/new?labels=preset-submission&title=${encodeURIComponent(title)}`;
        window.open(shortIssueUrl, "_blank", "noopener,noreferrer");
      }
    });
  }

  loadPresets();
})();

// --------------------------------------------------------------------------
// 6. Website Section Tabs & Deep-Link Routing (?tab=presets / #presets)
// --------------------------------------------------------------------------
(function initWebsiteTabs() {
  const TAB_ALIASES = {
    "": "overview",
    top: "overview",
    hero: "overview",
    overview: "overview",
    privacy: "overview",
    preview: "preview",
    presets: "presets",
    features: "features",
    install: "install",
    download: "install",
    changelog: "changelog",
    faq: "faq"
  };

  function resolveTabId(raw) {
    const clean = String(raw || "").replace(/^#/, "").trim().toLowerCase();
    return TAB_ALIASES[clean] || null;
  }

  function runTabInit() {
    const sections = document.querySelectorAll("[data-tab]");
    const tabBtns = document.querySelectorAll(".site-tab[data-tab-target]");
    const navLinks = document.querySelectorAll(".nav-links a[data-tab-target]");
    if (!sections.length || !tabBtns.length) return;

    document.body.classList.add("tabs-ready");

    function switchTab(rawTarget, updateUrl = true, scrollToTop = true) {
      const tabId = resolveTabId(rawTarget) || "overview";

      sections.forEach((sec) => {
        const isActive = sec.getAttribute("data-tab") === tabId;
        sec.classList.toggle("tab-active", isActive);
        if (isActive) {
          sec.querySelectorAll(".reveal").forEach((el) => el.classList.add("revealed"));
        }
      });

      tabBtns.forEach((btn) => {
        const active = btn.getAttribute("data-tab-target") === tabId;
        btn.classList.toggle("active", active);
        btn.setAttribute("aria-selected", String(active));
        if (active) {
          btn.scrollIntoView({ behavior: "smooth", block: "nearest", inline: "center" });
        }
      });

      navLinks.forEach((link) => {
        link.classList.toggle("active", link.getAttribute("data-tab-target") === tabId);
      });

      if (updateUrl) {
        const nextHash = `#${tabId}`;
        if (window.location.hash !== nextHash) {
          history.replaceState(null, "", nextHash);
        }
      }

      if (scrollToTop) {
        window.scrollTo({ top: 0, behavior: "smooth" });
      }
    }

    tabBtns.forEach((btn) => {
      btn.addEventListener("click", () => {
        switchTab(btn.getAttribute("data-tab-target"), true, true);
      });
    });

    document.querySelectorAll('a[href^="#"]').forEach((anchor) => {
      anchor.addEventListener("click", (e) => {
        const href = anchor.getAttribute("href");
        const mapped = resolveTabId(href);
        if (mapped) {
          e.preventDefault();
          switchTab(mapped, true, true);
        }
      });
    });

    const params = new URLSearchParams(window.location.search);
    const initialTab = resolveTabId(params.get("tab")) || resolveTabId(window.location.hash) || "overview";
    switchTab(initialTab, false, false);

    window.addEventListener("hashchange", () => {
      const hashTab = resolveTabId(window.location.hash);
      if (hashTab) {
        switchTab(hashTab, false, true);
      }
    });
  }

  if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", runTabInit);
  } else {
    runTabInit();
  }
})();
