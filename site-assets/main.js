(() => {
  const REPO_RAW_BASE = "https://github.com/PramateP/Aion_Launcher_by_Maze/raw/main/";
  const VERSION_RAW_URL = "https://raw.githubusercontent.com/PramateP/Aion_Launcher_by_Maze/main/version.json";

  const FALLBACK_META = {
    versionName: "2.21.0",
    versionCode: 48,
    apkFile: "GAC-Cockpit-Launcher-v2.21.0.apk",
    publishedAt: "2027-01-02",
    sizeLabel: "12.45 MB",
    releaseNotes:
      "- **เปลี่ยนชื่อแอปเป็น `GAC Cockpit Launcher` (ป้ายไอคอน: `GAC Cockpit`):** ครอบคลุมรถยนต์ในเครือ GAC ทุกรุ่น (AION, HYPTEC และ M8 PHEV)\n" +
      "- **อัปเดตชื่อบริการและไฟล์สำรองข้อมูล:** รองรับการกู้คืนไฟล์สำรองชื่อเดิมได้อัตโนมัติ\n" +
      "- **อัปเดตทับได้ทันที 100%:** คง Package ID (`com.gacaion.vlauncher`) และลายเซ็นเดิม ข้อมูลไม่สูญหาย"
  };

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

  document.addEventListener("DOMContentLoaded", () => {
    hydrateVersionJson();
    initShowcaseTabs();
    initMethodTabs();
    initCopyButton();
  });
})();
