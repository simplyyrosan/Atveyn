document.addEventListener("DOMContentLoaded", () => {
  // 1. 3D Mouse Parallax on Hero Stage
  const stage = document.getElementById("heroStage");
  const stageInner = document.getElementById("heroStageInner");

  if (stage && stageInner && window.matchMedia("(pointer: fine)").matches) {
    stage.addEventListener("mousemove", (e) => {
      const rect = stage.getBoundingClientRect();
      const x = (e.clientX - rect.left) / rect.width - 0.5;
      const y = (e.clientY - rect.top) / rect.height - 0.5;
      stageInner.style.transform = `rotateY(${x * 16}deg) rotateX(${-y * 14}deg)`;
    });

    stage.addEventListener("mouseleave", () => {
      stageInner.style.transform = "rotateY(0deg) rotateX(0deg)";
    });
  }

  // 2. Interactive Home Phone Demo (Present / Absent / Cancel)
  const pctEl = document.getElementById("demoPct");
  const ringEl = document.getElementById("demoRing");
  const badgeEl = document.getElementById("demoStatusBadge");
  const totalEl = document.getElementById("demoTotal");
  const presentEl = document.getElementById("demoPresent");
  const absentEl = document.getElementById("demoAbsent");
  const pendingEl = document.getElementById("demoPending");
  const demoBtns = document.querySelectorAll("[data-demo-status]");

  const circumference = 2 * Math.PI * 34; // r = 34
  if (ringEl) {
    ringEl.style.strokeDasharray = `${circumference}`;
  }

  function updateHeroDemo(status) {
    // Base: 11 present out of 12 conducted, 1 pending
    let present = 11;
    let absent = 1;
    let pending = 0;

    if (status === "present") {
      present += 1;
    } else if (status === "absent") {
      absent += 1;
    }

    const total = present + absent;
    const pct = total > 0 ? (present / total) * 100 : 100;

    if (pctEl) pctEl.textContent = `${pct.toFixed(1)}%`;
    if (totalEl) totalEl.textContent = total;
    if (presentEl) presentEl.textContent = present;
    if (absentEl) absentEl.textContent = absent;
    if (pendingEl) pendingEl.textContent = pending;

    if (ringEl) {
      const offset = circumference - (pct / 100) * circumference;
      ringEl.style.strokeDashoffset = `${offset}`;
      ringEl.style.stroke = pct >= 75 ? "#10B981" : "#EF4444";
    }

    if (badgeEl) {
      if (pct >= 75) {
        badgeEl.textContent = "• ON TRACK";
        badgeEl.className = "mini-badge";
      } else {
        badgeEl.textContent = "• SHORTAGE";
        badgeEl.className = "mini-badge red";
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

  demoBtns.forEach((btn) => {
    btn.addEventListener("click", () => {
      updateHeroDemo(btn.getAttribute("data-demo-status"));
    });
  });

  updateHeroDemo("present");

  // 3. Interactive What-If Simulator inside Quick Look Analytics Card
  let attendNext = 3;
  let missNext = 0;
  const basePresent = 18;
  const baseTotal = 24; // 75.0%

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
      simPctEl.textContent = `${newPct.toFixed(1)}%`;
      simPctEl.style.color = newPct >= 75 ? "#10B981" : "#EF4444";
    }
    if (simBoxEl) {
      simBoxEl.style.borderColor = newPct >= 75 ? "rgba(16, 185, 129, 0.4)" : "rgba(239, 68, 68, 0.4)";
      simBoxEl.style.background = newPct >= 75 ? "rgba(16, 185, 129, 0.14)" : "rgba(239, 68, 68, 0.14)";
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

  // 4. FAQ Accordion
  document.querySelectorAll(".faq-q").forEach((btn) => {
    btn.addEventListener("click", () => {
      const item = btn.parentElement;
      item.classList.toggle("open");
    });
  });

  // 5. Scroll Reveal
  const observer = new IntersectionObserver(
    (entries) => {
      entries.forEach((entry) => {
        if (entry.isIntersecting) {
          entry.target.classList.add("visible");
          observer.unobserve(entry.target);
        }
      });
    },
    { threshold: 0.12 }
  );

  document.querySelectorAll(".reveal").forEach((el) => observer.observe(el));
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
            const sub = subMap.get(slot.subjectId) || { name: "Subject", code: "", colorHex: "#7059FE" };
            const label = sub.code ? `${sub.name} (${sub.code})` : sub.name;
            const room = slot.room ? ` &bull; ${escapeHtml(slot.room)}` : "";
            return `
              <div class="slot-chip" style="border-left-color:${escapeHtml(sub.colorHex || "#7059FE")}">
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
    // Use GitHub Contents API (raw accept) first to bypass raw.githubusercontent.com's 5-min CDN cache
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
          <article class="preset-card">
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

      // Support direct #preset=<id> hash links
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

  // Upload Preset Modal Logic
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
        colorHex: /^#[0-9A-Fa-f]{6}$/.test(String(s.colorHex || "")) ? s.colorHex : "#7059FE",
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
      upMsg.style.color = "var(--emerald)";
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
          upMsg.style.color = "var(--emerald)";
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

      // Keep under ~1800 chars so mobile browsers & GitHub login?return_to= redirects never hit 414 URL Too Long
      if (fullIssueUrl.length <= 1800) {
        window.open(fullIssueUrl, "_blank", "noopener,noreferrer");
      } else {
        try {
          await navigator.clipboard.writeText(body);
          upMsg.style.color = "var(--emerald)";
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
