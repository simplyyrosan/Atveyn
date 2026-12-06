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
