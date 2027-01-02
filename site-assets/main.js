(() => {
  const REPO_RAW_BASE = "https://github.com/PramateP/Aion_Launcher_by_Maze/raw/main/";
  const VERSION_RAW_URL = "https://raw.githubusercontent.com/PramateP/Aion_Launcher_by_Maze/main/version.json";
  const FEEDBACK_CONFIG_RAW_URL = "https://raw.githubusercontent.com/PramateP/Aion_Launcher_by_Maze/main/feedback-config.json";
  const GITHUB_ISSUES_NEW_URL = "https://github.com/PramateP/Aion_Launcher_by_Maze/issues/new";

  const FALLBACK_META = {
    versionName: "2.22.0",
    versionCode: 49,
    apkFile: "GAC-Cockpit-Launcher-v2.22.0.apk",
    publishedAt: "2027-01-02",
    sizeLabel: "12.48 MB",
    releaseNotes:
      "- **เพิ่มระบบส่ง Feedback & แจ้งปัญหา (ทั้งในแอปและบนหน้าเว็บ):** ส่งตรงเข้า Google Sheets / Google Form โดยไม่ต้องล็อกอิน\n" +
      "- **ดักจับ Error/Crash อัตโนมัติแบบปลอดภัย:** ตัดเบอร์โทร Token ทะเบียนรถ และ VIN ออกก่อนส่ง พร้อมคิวส่งอัตโนมัติเมื่อต่อเน็ต"
  };

  let feedbackConfig = {
    enabled: true,
    mode: "apps_script",
    webhookUrl: "https://script.google.com/macros/s/AKfycbyEpM-qgm8iziNgBQf7X2ogUCfIITec4-6vpR-qGL7d_SSWeHkcKJYDWiZPJ1oSpTfm/exec",
    formResponseUrl: "",
    formEntries: {}
  };
  let currentAppVersionLabel = `v${FALLBACK_META.versionName} (${FALLBACK_META.versionCode})`;

  const SHOWCASE_SLIDES = {
    executive: {
      src: "./site-assets/hero-executive-gold.jpg",
      caption: "Executive Gold — ออบซิเดียนขัดเงาขอบทองแชมเปญ 24K พร้อมตัวรถ Top-Down แยกทรง, TPMS 4 ล้อ, เลขไมล์ดิจิทัล และทริป A/B คำนวณค่าไฟ 2569"
    },
    neon: {
      src: "./site-assets/theme-cyber-neon.jpg",
      caption: "Cyber Neon — โทนหลอดนีออนฟ้า Cyan ล้วนคมชัด พื้นหลังตารางเลเซอร์ พร้อมเลข 7-Segment เรืองแสงสำหรับขับกลางคืน"
    },
    m3light: {
      src: "./site-assets/theme-m3-light.jpg",
      caption: "M3 Minimal (โหมดสว่าง) — เรียบคลีนสไตล์ Material 3 ลดแสงสะท้อนกลางวัน ปรับสว่าง/มืด/อัตโนมัติตามเวลาได้"
    },
    charging: {
      src: "./site-assets/feature-charging.jpg",
      caption: "คำนวณเวลาชาร์จจริง & ตั้งเวลาชาร์จไฟบ้าน AC — เลือกเป้าหมาย % แบต, กำลังไฟตู้ชาร์จ และสั่งตั้งเวลาลงรถได้ตรงจากหน้าจอ"
    },
    settings: {
      src: "./site-assets/feature-settings.jpg",
      caption: "ศูนย์รวมการตั้งค่าจุดเดียว — เลือกรุ่นรถ, สไตล์ห้องโดยสาร, บัญชีรถ GAC, เครือข่าย, เรทค่าไฟ และอัปเดตแอปออนไลน์"
    }
  };

  function setTextAll(selector, value) {
    document.querySelectorAll(selector).forEach((el) => {
      el.textContent = value;
    });
  }

  function formatInlineMarkdown(text) {
    const escaped = text
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;");
    return escaped
      .replace(/\*\*([^*]+)\*\*/g, "<strong>$1</strong>")
      .replace(/`([^`]+)`/g, '<span class="code-inline">$1</span>');
  }

  function renderReleaseNotes(notes) {
    const list = document.getElementById("releaseNotesList");
    if (!list) return;
    const lines = String(notes || "")
      .split(/\r?\n/)
      .map((s) => s.trim())
      .filter(Boolean)
      .map((s) => s.replace(/^[-*•]\s*/, ""));
    if (!lines.length) return;
    list.innerHTML = lines.map((line) => `<li>${formatInlineMarkdown(line)}</li>`).join("");
  }

  function resolveDownloadUrls(apkFile) {
    const cleanFile = String(apkFile || FALLBACK_META.apkFile).trim();
    const localUrl = `./${encodeURIComponent(cleanFile)}`;
    const mirrorUrl = `${REPO_RAW_BASE}${encodeURIComponent(cleanFile)}`;
    return { cleanFile, localUrl, mirrorUrl };
  }

  function applyMetadata(meta) {
    const merged = { ...FALLBACK_META, ...meta };
    const { cleanFile, localUrl, mirrorUrl } = resolveDownloadUrls(merged.apkFile);

    setTextAll(".js-ver", `v${merged.versionName}`);
    setTextAll(".js-ver-code", `Build ${merged.versionCode}`);
    currentAppVersionLabel = `v${merged.versionName} (${merged.versionCode})`;
    setTextAll(".js-date", merged.publishedAt || FALLBACK_META.publishedAt);
    setTextAll(".js-apk-name", cleanFile);

    if (merged.apkSizeBytes && Number(merged.apkSizeBytes) > 0) {
      const mb = (Number(merged.apkSizeBytes) / (1024 * 1024)).toFixed(2);
      setTextAll(".js-apk-size", `${mb} MB`);
    } else {
      setTextAll(".js-apk-size", merged.sizeLabel || FALLBACK_META.sizeLabel);
    }

    document.querySelectorAll(".js-dl-primary").forEach((a) => {
      a.setAttribute("href", localUrl);
      a.setAttribute("download", cleanFile);
    });
    document.querySelectorAll(".js-dl-mirror").forEach((a) => {
      a.setAttribute("href", mirrorUrl);
      a.setAttribute("download", cleanFile);
    });

    const copyBtn = document.getElementById("copyLinkBtn");
    if (copyBtn) {
      copyBtn.dataset.url = mirrorUrl;
    }

    renderReleaseNotes(merged.releaseNotes);
  }

  async function hydrateVersionJson() {
    applyMetadata(FALLBACK_META);
    try {
      const res = await fetch(`./version.json?ts=${Date.now()}`, { cache: "no-store" });
      if (res.ok) {
        const data = await res.json();
        applyMetadata(data);
        return;
      }
    } catch (_) {
      // Fallback to raw GitHub when opened locally via file://
    }
    try {
      const res = await fetch(`${VERSION_RAW_URL}?ts=${Date.now()}`, { cache: "no-store" });
      if (res.ok) {
        const data = await res.json();
        applyMetadata(data);
      }
    } catch (_) {
      // Keep embedded fallback metadata offline
    }
  }

  function initShowcaseTabs() {
    const img = document.getElementById("showcaseImg");
    const caption = document.getElementById("showcaseCaption");
    const buttons = document.querySelectorAll("[data-slide]");
    if (!img || !caption || !buttons.length) return;

    buttons.forEach((btn) => {
      btn.addEventListener("click", () => {
        const key = btn.getAttribute("data-slide");
        const slide = SHOWCASE_SLIDES[key];
        if (!slide) return;
        buttons.forEach((b) => b.classList.remove("active"));
        btn.classList.add("active");
        img.style.opacity = "0.25";
        const nextImg = new Image();
        nextImg.onload = () => {
          img.src = slide.src;
          img.alt = slide.caption;
          caption.textContent = slide.caption;
          img.style.opacity = "1";
        };
        nextImg.onerror = () => {
          img.style.opacity = "1";
        };
        nextImg.src = slide.src;
      });
    });
  }

  function initMethodTabs() {
    const buttons = document.querySelectorAll("[data-method]");
    const panels = document.querySelectorAll("[data-method-panel]");
    buttons.forEach((btn) => {
      btn.addEventListener("click", () => {
        const id = btn.getAttribute("data-method");
        buttons.forEach((b) => b.classList.toggle("active", b === btn));
        panels.forEach((p) => p.classList.toggle("active", p.getAttribute("data-method-panel") === id));
      });
    });
  }

  function initCopyButton() {
    const btn = document.getElementById("copyLinkBtn");
    const toast = document.getElementById("copyToast");
    if (!btn || !toast) return;
    btn.addEventListener("click", async () => {
      const url = btn.dataset.url || `${REPO_RAW_BASE}${FALLBACK_META.apkFile}`;
      try {
        await navigator.clipboard.writeText(url);
        toast.textContent = "คัดลอกลิงก์ดาวน์โหลด APK เรียบร้อยแล้ว";
      } catch (_) {
        const tmp = document.createElement("textarea");
        tmp.value = url;
        document.body.appendChild(tmp);
        tmp.select();
        try { document.execCommand("copy"); } catch (__) {}
        document.body.removeChild(tmp);
        toast.textContent = "คัดลอกลิงก์ดาวน์โหลด APK เรียบร้อยแล้ว";
      }
      setTimeout(() => { toast.textContent = ""; }, 3500);
    });
  }

  async function loadFeedbackConfig() {
    try {
      const res = await fetch(`./feedback-config.json?ts=${Date.now()}`, { cache: "no-store" });
      if (res.ok) {
        feedbackConfig = await res.json();
        return;
      }
    } catch (_) {}
    try {
      const res = await fetch(`${FEEDBACK_CONFIG_RAW_URL}?ts=${Date.now()}`, { cache: "no-store" });
      if (res.ok) {
        feedbackConfig = await res.json();
      }
    } catch (_) {}
  }

  function buildIssueFallbackUrl(payload) {
    const title = `[${String(payload.category || "feedback").toUpperCase()}] ${payload.carModel} — ${String(payload.message || "").slice(0, 60)}`;
    const body = [
      `**ช่องทาง:** หน้าเว็บ (Web Page)`,
      `**คะแนน:** ${payload.rating}/5`,
      `**รุ่นรถ:** ${payload.carModel}`,
      `**เวอร์ชันแอป:** ${payload.appVersion}`,
      `**อุปกรณ์ / กล่อง AI Box:** ${payload.deviceInfo || "-"}`,
      payload.contact ? `**ติดต่อกลับ:** ${payload.contact}` : "",
      "",
      "### รายละเอียด",
      payload.message || "-"
    ].filter(Boolean).join("\n");
    return `${GITHUB_ISSUES_NEW_URL}?title=${encodeURIComponent(title)}&body=${encodeURIComponent(body)}`;
  }

  function initFeedbackForm() {
    const form = document.getElementById("feedbackForm");
    if (!form) return;
    const starBtns = document.querySelectorAll(".star-btn");
    const statusEl = document.getElementById("fbStatus");
    const submitBtn = document.getElementById("fbSubmitBtn");
    const copyBtn = document.getElementById("fbCopyBtn");
    let rating = 5;

    function updateStars(val) {
      rating = val;
      starBtns.forEach((b) => {
        b.classList.toggle("active", Number(b.getAttribute("data-star")) <= rating);
      });
    }

    starBtns.forEach((btn) => {
      btn.addEventListener("click", () => updateStars(Number(btn.getAttribute("data-star")) || 5));
    });

    function readPayload() {
      return {
        source: "website",
        category: document.getElementById("fbCategory")?.value || "feature",
        rating,
        carModel: document.getElementById("fbCarModel")?.value || "AION V",
        appVersion: currentAppVersionLabel,
        deviceInfo: (document.getElementById("fbDevice")?.value || "").trim(),
        message: (document.getElementById("fbMessage")?.value || "").trim(),
        contact: (document.getElementById("fbContact")?.value || "").trim(),
        diagnostics: `Web UA: ${navigator.userAgent}`,
        crashTrace: ""
      };
    }

    function setStatus(html, isError = false) {
      if (!statusEl) return;
      statusEl.classList.toggle("is-error", isError);
      statusEl.innerHTML = html;
    }

    copyBtn?.addEventListener("click", async () => {
      const p = readPayload();
      const text = `[GAC Cockpit Feedback — ${p.category.toUpperCase()}] (${p.rating}/5)\nรุ่นรถ: ${p.carModel}\nแอป: ${p.appVersion}\nอุปกรณ์: ${p.deviceInfo || "-"}\nติดต่อกลับ: ${p.contact || "-"}\n\n${p.message || "-"}`;
      try {
        await navigator.clipboard.writeText(text);
        setStatus("คัดลอกข้อความเรียบร้อยแล้ว");
      } catch (_) {
        const tmp = document.createElement("textarea");
        tmp.value = text;
        document.body.appendChild(tmp);
        tmp.select();
        try { document.execCommand("copy"); } catch (__) {}
        document.body.removeChild(tmp);
        setStatus("คัดลอกข้อความเรียบร้อยแล้ว");
      }
    });

    form.addEventListener("submit", async (e) => {
      e.preventDefault();
      const payload = readPayload();
      if (payload.message.length < 3) {
        setStatus("กรุณากรอกรายละเอียดข้อเสนอแนะหรือปัญหาที่พบก่อนส่ง", true);
        return;
      }

      const webhookUrl = String(feedbackConfig?.webhookUrl || "").trim();
      const formUrl = String(feedbackConfig?.formResponseUrl || "").trim();
      const mode = String(feedbackConfig?.mode || "apps_script").toLowerCase();

      submitBtn.disabled = true;
      setStatus("กำลังส่งข้อความ...");

      try {
        if (feedbackConfig?.enabled !== false && mode === "apps_script" && webhookUrl.startsWith("https://")) {
          await fetch(webhookUrl, {
            method: "POST",
            mode: "no-cors",
            headers: { "Content-Type": "text/plain;charset=utf-8" },
            body: JSON.stringify(payload)
          });
          setStatus("ส่งข้อความถึงทีมพัฒนาเรียบร้อยแล้ว ขอบคุณสำหรับความคิดเห็นครับ!");
          form.reset();
          updateStars(5);
          return;
        }
        if (feedbackConfig?.enabled !== false && formUrl.startsWith("https://")) {
          const entries = feedbackConfig?.formEntries || {};
          const params = new URLSearchParams();
          Object.entries(entries).forEach(([k, entryId]) => {
            if (entryId) params.set(entryId, String(payload[k] ?? ""));
          });
          await fetch(formUrl, {
            method: "POST",
            mode: "no-cors",
            headers: { "Content-Type": "application/x-www-form-urlencoded;charset=UTF-8" },
            body: params.toString()
          });
          setStatus("ส่งข้อความเข้าแบบฟอร์มเรียบร้อยแล้ว ขอบคุณครับ!");
          form.reset();
          updateStars(5);
          return;
        }
      } catch (_) {
        // Fall through to local save + GitHub Issue fallback
      } finally {
        submitBtn.disabled = false;
      }

      try {
        const saved = JSON.parse(localStorage.getItem("gac_cockpit_web_feedback") || "[]");
        saved.push({ ...payload, savedAt: new Date().toISOString() });
        localStorage.setItem("gac_cockpit_web_feedback", JSON.stringify(saved.slice(-20)));
      } catch (_) {}

      const issueUrl = buildIssueFallbackUrl(payload);
      setStatus(
        `บันทึกร่างข้อความในเครื่องแล้ว — สามารถกด <a href="${issueUrl}" target="_blank" rel="noopener">ส่งผ่าน GitHub Issues ได้ทันที</a> หรือรอเปิดรับผ่าน Google Sheets อัตโนมัติ`
      );
    });
  }

  document.addEventListener("DOMContentLoaded", () => {
    hydrateVersionJson();
    loadFeedbackConfig();
    initShowcaseTabs();
    initMethodTabs();
    initCopyButton();
    initFeedbackForm();
  });
})();
