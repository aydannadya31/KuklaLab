// KuklaLab Web UI Controller
(() => {
  const stageCanvas = document.getElementById("stageCanvas");
  const stageCtx = stageCanvas.getContext("2d");
  const rigModal = document.getElementById("rigModal");
  const rigCanvas = document.getElementById("rigCanvas");
  const rigCtx = rigCanvas.getContext("2d");
  const rigJointBadge = document.getElementById("rigJointBadge");
  const photoInput = document.getElementById("photoInput");
  const styleGrid = document.getElementById("styleGrid");
  const themeRow = document.getElementById("themeRow");
  const activeStyleSub = document.getElementById("activeStyleSub");
  const statusDot = document.getElementById("statusDot");
  const stageHint = document.getElementById("stageHint");
  const customBar = document.getElementById("customBar");
  const customPoseCount = document.getElementById("customPoseCount");
  const customPoseHint = document.getElementById("customPoseHint");
  const btnCustomAdd = document.getElementById("btnCustomAdd");
  const btnCustomToggle = document.getElementById("btnCustomToggle");
  const btnCustomClear = document.getElementById("btnCustomClear");
  const toastEl = document.getElementById("toast");

  const engine = new RagdollPhysicsEngine();

  const state = {
    assets: null,
    draftCanvas: null,
    draftRig: JSON.parse(JSON.stringify(DEFAULT_SAMPLE_RIG)),
    draftRemoveBg: false,
    styleId: "IDLE_STAND",
    themeId: "STUDIO_DARK",
    isPlaying: true,
    speed: 1.0,
    gravity: 1.0,
    bounciness: 0.45,
    showSkeleton: false,
    customKeyframes: [],
    isPoseCapture: true
  };

  let toastTimer = null;
  function showToast(msg) {
    toastEl.textContent = msg;
    toastEl.classList.add("visible");
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => toastEl.classList.remove("visible"), 2200);
  }

  // Build style cards
  function renderStyleCards() {
    styleGrid.innerHTML = "";
    for (const style of ANIMATION_STYLES) {
      const btn = document.createElement("button");
      btn.className = "style-card" + (style.id === state.styleId ? " selected" : "");
      btn.innerHTML = `<div class="st-head">${style.title}</div><div class="st-sub">${style.subtitle}</div>`;
      btn.onclick = () => selectStyle(style.id);
      styleGrid.appendChild(btn);
    }
  }

  function renderThemeChips() {
    themeRow.innerHTML = "";
    for (const t of STAGE_THEMES) {
      const btn = document.createElement("button");
      btn.className = "chip" + (t.id === state.themeId ? " selected" : "");
      btn.textContent = t.title;
      btn.onclick = () => {
        state.themeId = t.id;
        renderThemeChips();
      };
      themeRow.appendChild(btn);
    }
  }

  function updateHud() {
    const s = ANIMATION_STYLES.find(x => x.id === state.styleId) || ANIMATION_STYLES[0];
    activeStyleSub.textContent = `${s.title} • ${s.subtitle}`;
    statusDot.classList.toggle("paused", !state.isPlaying);
    document.getElementById("btnPlayPause").title = state.isPlaying ? "Duraklat" : "Oynat";
    document.getElementById("playIcon").textContent = state.isPlaying ? "⏸" : "▶";
    document.getElementById("chkSkeleton").checked = state.showSkeleton;
    document.getElementById("btnRailSkeleton").classList.toggle("accent-mint", state.showSkeleton);

    const isCustom = state.styleId === "CUSTOM_LOOP";
    customBar.classList.toggle("hidden", !isCustom);
    stageHint.style.display = isCustom ? "none" : "block";
    stageHint.textContent = s.purePhysics
      ? "Kişiyi fare veya parmakla yakalayıp sürükleyin veya fırlatın"
      : "Kişiyi canlı animasyon sırasında bile yakalayıp çekebilirsiniz";

    if (isCustom) {
      customPoseCount.textContent = `Kayıtlı Poz: ${state.customKeyframes.length} / 8`;
      customPoseHint.textContent = state.isPoseCapture
        ? "Eklemleri sürükleyip Poz Ekle'ye basın"
        : "Özel sekans oynatılıyor";
      btnCustomAdd.style.display = state.isPoseCapture ? "inline-flex" : "none";
      btnCustomToggle.textContent = state.isPoseCapture ? "▶ Oynat" : "✋ Pozla";
      btnCustomClear.style.display = state.customKeyframes.length > 0 ? "inline-flex" : "none";
    }
  }

  function selectStyle(styleId) {
    state.styleId = styleId;
    state.isPlaying = true;
    if (styleId === "CUSTOM_LOOP") {
      state.isPoseCapture = state.customKeyframes.length < 2;
      if (state.isPoseCapture) state.showSkeleton = true;
    }
    if (styleId === "RAGDOLL") {
      engine.gentleRelease();
    }
    renderStyleCards();
    updateHud();
  }

  // Resize stage canvas cleanly with DPR
  function resizeStage() {
    const rect = stageCanvas.parentElement.getBoundingClientRect();
    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    stageCanvas.width = Math.max(100, Math.round(rect.width * dpr));
    stageCanvas.height = Math.max(100, Math.round(rect.height * dpr));
    stageCtx.setTransform(dpr, 0, 0, dpr, 0, 0);
    if (state.assets) {
      engine.configure(
        state.assets.rig,
        state.assets.sourceCanvas.width,
        state.assets.sourceCanvas.height,
        rect.width,
        rect.height,
        false
      );
    }
  }
  window.addEventListener("resize", resizeStage);

  // Pointer drag/fling on Stage Canvas
  function getCanvasPos(canvas, ev) {
    const rect = canvas.getBoundingClientRect();
    return { x: ev.clientX - rect.left, y: ev.clientY - rect.top };
  }

  stageCanvas.addEventListener("pointerdown", (ev) => {
    stageCanvas.setPointerCapture(ev.pointerId);
    const p = getCanvasPos(stageCanvas, ev);
    engine.grabNearest(p.x, p.y, 140);
  });
  stageCanvas.addEventListener("pointermove", (ev) => {
    if (!engine.grabbedJoint) return;
    const p = getCanvasPos(stageCanvas, ev);
    engine.drag(p.x, p.y);
  });
  stageCanvas.addEventListener("pointerup", () => engine.release());
  stageCanvas.addEventListener("pointercancel", () => engine.release());

  // Load default sample image
  function loadSampleImage() {
    const img = new Image();
    img.onload = () => {
      const srcCanvas = PhotoRigProcessor.scaleImageToCanvas(img, 860);
      state.draftCanvas = srcCanvas;
      state.draftRig = JSON.parse(JSON.stringify(DEFAULT_SAMPLE_RIG));
      state.draftRemoveBg = false;
      state.assets = PhotoRigProcessor.buildPuppetAssets(srcCanvas, state.draftRig, false);
      const rect = stageCanvas.parentElement.getBoundingClientRect();
      engine.configure(state.assets.rig, srcCanvas.width, srcCanvas.height, rect.width, rect.height, true);
      showToast("Örnek Model ragdoll için hazır");
    };
    img.src = window.KUKLA_DEFAULT_SAMPLE_URI || "assets/sample.png";
  }

  // Upload user photo
  photoInput.addEventListener("change", (ev) => {
    const file = ev.target.files && ev.target.files[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      const img = new Image();
      img.onload = () => {
        const srcCanvas = PhotoRigProcessor.scaleImageToCanvas(img, 860);
        state.draftCanvas = srcCanvas;
        state.draftRig = PhotoRigProcessor.autoEstimateRig(srcCanvas);
        state.draftRemoveBg = true;
        openRigEditor();
      };
      img.src = reader.result;
    };
    reader.readAsDataURL(file);
    photoInput.value = "";
  });

  // Rig Editor Logic
  let rigActiveJoint = null;
  let rigLayout = { ox: 0, oy: 0, dw: 100, dh: 100 };

  function openRigEditor() {
    if (!state.draftCanvas && state.assets) {
      state.draftCanvas = state.assets.sourceCanvas;
      state.draftRig = JSON.parse(JSON.stringify(state.assets.rig));
      state.draftRemoveBg = state.assets.removeBackground;
    }
    if (!state.draftCanvas) return;
    document.getElementById("chkRigRemoveBg").checked = state.draftRemoveBg;
    rigModal.classList.remove("hidden");
    drawRigEditor();
  }

  function closeRigEditor() {
    rigModal.classList.add("hidden");
    rigActiveJoint = null;
    rigJointBadge.classList.add("hidden");
  }

  function drawRigEditor() {
    if (rigModal.classList.contains("hidden") || !state.draftCanvas) return;
    const rect = rigCanvas.parentElement.getBoundingClientRect();
    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    rigCanvas.width = Math.max(100, Math.round(rect.width * dpr));
    rigCanvas.height = Math.max(100, Math.round(rect.height * dpr));
    rigCtx.setTransform(dpr, 0, 0, dpr, 0, 0);

    const bw = rect.width, bh = rect.height;
    rigCtx.fillStyle = "#151923";
    rigCtx.fillRect(0, 0, bw, bh);

    const iw = state.draftCanvas.width, ih = state.draftCanvas.height;
    const scale = Math.min(bw / iw, bh / ih) * 0.92;
    const dw = iw * scale, dh = ih * scale;
    const ox = (bw - dw) * 0.5, oy = (bh - dh) * 0.5;
    rigLayout = { ox, oy, dw, dh };

    rigCtx.drawImage(state.draftCanvas, ox, oy, dw, dh);
    rigCtx.fillStyle = "rgba(0,0,0,0.18)";
    rigCtx.fillRect(ox, oy, dw, dh);

    const R = state.draftRig;
    rigCtx.lineCap = "round";
    for (const [a, b] of SKELETON_BONES) {
      const ax = ox + R[a].x * dw, ay = oy + R[a].y * dh;
      const bx = ox + R[b].x * dw, by = oy + R[b].y * dh;
      rigCtx.strokeStyle = "rgba(0,0,0,0.55)";
      rigCtx.lineWidth = 7;
      rigCtx.beginPath(); rigCtx.moveTo(ax, ay); rigCtx.lineTo(bx, by); rigCtx.stroke();
      rigCtx.strokeStyle = "#2dd4bf";
      rigCtx.lineWidth = 3.5;
      rigCtx.beginPath(); rigCtx.moveTo(ax, ay); rigCtx.lineTo(bx, by); rigCtx.stroke();
    }

    for (const jm of JOINT_META) {
      const j = R[jm.id];
      const cx = ox + j.x * dw, cy = oy + j.y * dh;
      const selected = jm.id === rigActiveJoint;
      const color = jm.group === "core" ? "#ff6b35" : (jm.group === "arm" ? "#2dd4bf" : "#fbbf24");
      const r = selected ? 12 : 8;
      if (selected) {
        rigCtx.fillStyle = "rgba(255,107,53,0.28)";
        rigCtx.beginPath(); rigCtx.arc(cx, cy, 22, 0, Math.PI * 2); rigCtx.fill();
      }
      rigCtx.fillStyle = color;
      rigCtx.strokeStyle = "#ffffff";
      rigCtx.lineWidth = 2.5;
      rigCtx.beginPath(); rigCtx.arc(cx, cy, r, 0, Math.PI * 2); rigCtx.fill(); rigCtx.stroke();
    }
  }

  rigCanvas.addEventListener("pointerdown", (ev) => {
    rigCanvas.setPointerCapture(ev.pointerId);
    const p = getCanvasPos(rigCanvas, ev);
    let nearest = null, minD = 42;
    for (const jm of JOINT_META) {
      const j = state.draftRig[jm.id];
      const cx = rigLayout.ox + j.x * rigLayout.dw;
      const cy = rigLayout.oy + j.y * rigLayout.dh;
      const d = Math.hypot(cx - p.x, cy - p.y);
      if (d < minD) { minD = d; nearest = jm; }
    }
    rigActiveJoint = nearest ? nearest.id : null;
    if (nearest) {
      rigJointBadge.textContent = `Taşınıyor: ${nearest.label}`;
      rigJointBadge.classList.remove("hidden");
    }
    drawRigEditor();
  });

  rigCanvas.addEventListener("pointermove", (ev) => {
    if (!rigActiveJoint) return;
    const p = getCanvasPos(rigCanvas, ev);
    state.draftRig[rigActiveJoint] = {
      x: clamp((p.x - rigLayout.ox) / rigLayout.dw, 0.03, 0.97),
      y: clamp((p.y - rigLayout.oy) / rigLayout.dh, 0.03, 0.97)
    };
    drawRigEditor();
  });

  rigCanvas.addEventListener("pointerup", () => {
    rigActiveJoint = null;
    rigJointBadge.classList.add("hidden");
    drawRigEditor();
  });

  // Wire controls
  document.getElementById("btnPickPhoto").onclick = () => photoInput.click();
  document.getElementById("btnSidebarPhoto").onclick = () => photoInput.click();
  document.getElementById("btnEditRig").onclick = openRigEditor;
  document.getElementById("btnRigClose").onclick = closeRigEditor;
  document.getElementById("btnRigAutoFit").onclick = () => {
    if (!state.draftCanvas) return;
    state.draftRig = PhotoRigProcessor.autoEstimateRig(state.draftCanvas);
    drawRigEditor();
    showToast("Eklemler otomatik hizalandı");
  };
  document.getElementById("chkRigRemoveBg").onchange = (e) => {
    state.draftRemoveBg = e.target.checked;
  };
  document.getElementById("btnRigApply").onclick = () => {
    if (!state.draftCanvas) return;
    state.assets = PhotoRigProcessor.buildPuppetAssets(state.draftCanvas, state.draftRig, state.draftRemoveBg);
    const rect = stageCanvas.parentElement.getBoundingClientRect();
    engine.configure(state.assets.rig, state.draftCanvas.width, state.draftCanvas.height, rect.width, rect.height, true);
    closeRigEditor();
    showToast("Kukla güncellendi!");
  };

  document.getElementById("btnPlayPause").onclick = () => {
    state.isPlaying = !state.isPlaying;
    updateHud();
  };
  document.getElementById("btnJump").onclick = () => engine.jump();
  document.getElementById("btnTumble").onclick = () => engine.tumble();
  document.getElementById("btnReset").onclick = () => engine.resetPose();
  document.getElementById("btnRailSkeleton").onclick = () => {
    state.showSkeleton = !state.showSkeleton;
    updateHud();
  };
  document.getElementById("chkSkeleton").onchange = (e) => {
    state.showSkeleton = e.target.checked;
    updateHud();
  };
  document.getElementById("btnLoadDefault").onclick = () => loadSampleImage();

  document.getElementById("rngGravity").oninput = (e) => {
    state.gravity = parseFloat(e.target.value);
    document.getElementById("valGravity").textContent = `${Math.round(state.gravity * 100)}%`;
  };
  document.getElementById("rngSpeed").oninput = (e) => {
    state.speed = parseFloat(e.target.value);
    document.getElementById("valSpeed").textContent = `${state.speed.toFixed(1)}x`;
  };
  document.getElementById("rngBounce").oninput = (e) => {
    state.bounciness = parseFloat(e.target.value);
    document.getElementById("valBounce").textContent = `${Math.round(state.bounciness * 100)}%`;
  };

  // Custom keyframe controls
  btnCustomAdd.onclick = () => {
    const offsets = engine.captureNormalizedOffsets();
    const idx = state.customKeyframes.length + 1;
    state.customKeyframes = [...state.customKeyframes, { label: `Poz ${idx}`, offsets }].slice(-8);
    updateHud();
    showToast(`Poz ${idx} kaydedildi`);
  };
  btnCustomToggle.onclick = () => {
    if (state.isPoseCapture && state.customKeyframes.length < 2) {
      showToast("Oynatmak için en az 2 poz ekleyin");
      return;
    }
    state.isPoseCapture = !state.isPoseCapture;
    state.isPlaying = !state.isPoseCapture;
    updateHud();
  };
  btnCustomClear.onclick = () => {
    state.customKeyframes = [];
    state.isPoseCapture = true;
    updateHud();
    showToast("Özel pozlar temizlendi");
  };

  // Download PNG Frame
  document.getElementById("btnDownloadFrame").onclick = () => {
    const link = document.createElement("a");
    link.download = `kuklalab_${Date.now()}.png`;
    link.href = stageCanvas.toDataURL("image/png");
    link.click();
    showToast("Kare PNG olarak indirildi");
  };

  // Main 60fps loop
  let lastTs = 0;
  function tick(ts) {
    const dt = lastTs === 0 ? 0.016 : (ts - lastTs) / 1000;
    lastTs = ts;
    const rect = stageCanvas.parentElement.getBoundingClientRect();
    if (state.assets && engine.isInitialized()) {
      engine.step(dt, {
        styleId: state.styleId,
        isPlaying: state.isPlaying,
        speed: state.speed,
        gravity: state.gravity,
        bounciness: state.bounciness,
        customKeyframes: state.customKeyframes,
        isPoseCapture: state.isPoseCapture
      });
    }
    StageRenderer.drawStage(stageCtx, rect.width, rect.height, state.themeId, state.assets, engine, state.showSkeleton);
    requestAnimationFrame(tick);
  }

  // Boot
  renderStyleCards();
  renderThemeChips();
  updateHud();
  resizeStage();
  loadSampleImage();
  requestAnimationFrame(tick);
})();
