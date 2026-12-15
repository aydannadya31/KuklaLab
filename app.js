// KuklaLab Web UI Controller — Full Feature Parity (52 Outfits/Costumes + 10 Studio & Game Features)
(() => {
  const stageCanvas = document.getElementById("stageCanvas");
  const stageCtx = stageCanvas.getContext("2d");
  const rigModal = document.getElementById("rigModal");
  const rigCanvas = document.getElementById("rigCanvas");
  const rigCtx = rigCanvas.getContext("2d");
  const rigJointBadge = document.getElementById("rigJointBadge");
  const photoInput = document.getElementById("photoInput");
  const secondPhotoInput = document.getElementById("secondPhotoInput");

  const styleGrid = document.getElementById("styleGrid");
  const themeRow = document.getElementById("themeRow");
  const outfitGrid = document.getElementById("outfitGrid");
  const styleComboStrip = document.getElementById("styleComboStrip");
  const colorFilterStrip = document.getElementById("colorFilterStrip");
  const wardrobeMatchCount = document.getElementById("wardrobeMatchCount");
  const accessoryGrid = document.getElementById("accessoryGrid");
  const forceToolGrid = document.getElementById("forceToolGrid");
  const propGrid = document.getElementById("propGrid");
  const miniGameList = document.getElementById("miniGameList");
  const posePackList = document.getElementById("posePackList");

  const activeStyleSub = document.getElementById("activeStyleSub");
  const statusDot = document.getElementById("statusDot");
  const stageHint = document.getElementById("stageHint");
  const customBar = document.getElementById("customBar");
  const customPoseCount = document.getElementById("customPoseCount");
  const btnCustomAdd = document.getElementById("btnCustomAdd");
  const btnCustomToggle = document.getElementById("btnCustomToggle");
  const btnCustomClear = document.getElementById("btnCustomClear");
  const toastEl = document.getElementById("toast");

  const miniGameHud = document.getElementById("miniGameHud");
  const miniGameTitle = document.getElementById("miniGameTitle");
  const miniGameScore = document.getElementById("miniGameScore");
  const miniGameHigh = document.getElementById("miniGameHigh");
  const pinHud = document.getElementById("pinHud");
  const pinCountLabel = document.getElementById("pinCountLabel");
  const recHud = document.getElementById("recHud");
  const recTimerLabel = document.getElementById("recTimerLabel");
  const activeOutfitBanner = document.getElementById("activeOutfitBanner");
  const puppetTargetRow = document.getElementById("puppetTargetRow");

  // Engines
  const primaryEngine = new RagdollPhysicsEngine(0);
  const secondaryEngine = new RagdollPhysicsEngine(0.22);
  const propsEngine = new StagePropsEngine();
  const miniGame = new MiniGameEngine();
  const audio = new StudioAudioEngine();

  const state = {
    assets: null,
    secondaryAssets: null,
    hasSecondPuppet: false,
    activePuppetSlot: 0, // 0 = Puppet 1, 1 = Puppet 2
    primaryOutfitId: null,
    secondaryOutfitId: null,
    primaryAccessories: new Set(),
    secondaryAccessories: new Set(),

    draftCanvas: null,
    draftRig: JSON.parse(JSON.stringify(DEFAULT_SAMPLE_RIG)),
    draftRemoveBg: false,
    draftForSecond: false,

    styleId: "IDLE_STAND",
    themeId: "STUDIO_DARK",
    isPlaying: true,
    slowMotion: false,
    speed: 1.0,
    gravity: 1.0,
    bounciness: 0.45,
    showSkeleton: false,
    showTrails: true,
    forceTool: "GRAB",

    beatSync: false,
    bpm: 118,
    beatAccumSec: 0,
    beatEnergy: 0,

    customKeyframes: [],
    isPoseCapture: true,
    posePacks: PoseLibraryStore.loadAll(),

    wardrobeTab: "READY_WEAR",
    wardrobeSearch: "",
    colorFilterId: "ALL",
    isRecording: false,
    aiBusy: false
  };

  let toastTimer = null;
  function showToast(msg) {
    toastEl.textContent = msg;
    toastEl.classList.add("visible");
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => toastEl.classList.remove("visible"), 2600);
  }

  function getActiveOutfitId() {
    return state.activePuppetSlot === 1 ? state.secondaryOutfitId : state.primaryOutfitId;
  }

  function setActiveOutfitId(id) {
    if (state.activePuppetSlot === 1) state.secondaryOutfitId = id;
    else state.primaryOutfitId = id;
  }

  function getActiveAccessories() {
    return state.activePuppetSlot === 1 ? state.secondaryAccessories : state.primaryAccessories;
  }

  function findOutfit(id) {
    return id ? OUTFIT_CATALOG.find(o => o.id === id) || null : null;
  }

  // ===== SIDEBAR TABS =====
  document.querySelectorAll(".tab-btn").forEach(btn => {
    btn.onclick = () => {
      const target = btn.dataset.tab;
      document.querySelectorAll(".tab-btn").forEach(b => b.classList.toggle("active", b === btn));
      document.querySelectorAll(".tab-panel").forEach(p => p.classList.toggle("active", p.id === `panel-${target}`));
    };
  });

  document.querySelectorAll(".sub-tab[data-wtab]").forEach(btn => {
    btn.onclick = () => {
      state.wardrobeTab = btn.dataset.wtab;
      document.querySelectorAll(".sub-tab[data-wtab]").forEach(b => b.classList.toggle("active", b === btn));
      const isAcc = state.wardrobeTab === "ACCESSORIES";
      document.getElementById("wardrobeControls").classList.toggle("hidden", isAcc);
      outfitGrid.classList.toggle("hidden", isAcc);
      document.getElementById("accessorySection").classList.toggle("hidden", !isAcc);
      renderWardrobe();
    };
  });

  document.getElementById("btnTargetP1").onclick = () => {
    state.activePuppetSlot = 0;
    updatePuppetSlotUI();
    renderWardrobe();
  };
  document.getElementById("btnTargetP2").onclick = () => {
    state.activePuppetSlot = 1;
    updatePuppetSlotUI();
    renderWardrobe();
  };

  function updatePuppetSlotUI() {
    puppetTargetRow.classList.toggle("hidden", !state.hasSecondPuppet);
    document.getElementById("btnTargetP1").classList.toggle("active", state.activePuppetSlot === 0);
    document.getElementById("btnTargetP2").classList.toggle("active", state.activePuppetSlot === 1);
  }

  // ===== RENDER CONTROLS (Safe DOM Construction) =====
  function renderStyleCards() {
    styleGrid.innerHTML = "";
    for (const style of ANIMATION_STYLES) {
      const btn = document.createElement("button");
      btn.className = "style-card" + (style.id === state.styleId ? " selected" : "");
      const h = document.createElement("div");
      h.className = "st-head";
      h.textContent = style.title;
      const sub = document.createElement("div");
      sub.className = "st-sub";
      sub.textContent = style.subtitle;
      btn.append(h, sub);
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

  function renderStyleCombos() {
    if (!styleComboStrip) return;
    const activeId = getActiveOutfitId();
    const accSet = getActiveAccessories();
    styleComboStrip.innerHTML = "";
    for (const combo of STYLE_MATCH_COMBOS) {
      const outfit = findOutfit(combo.outfitId);
      const isSelected = activeId === combo.outfitId &&
        combo.accessories.every(a => accSet.has(a)) &&
        state.themeId === combo.themeId;

      const card = document.createElement("button");
      card.className = "combo-card" + (isSelected ? " selected" : "");

      const top = document.createElement("div");
      top.className = "combo-card-top";
      const dots = document.createElement("div");
      dots.className = "color-dot-pair";
      if (outfit) {
        for (const col of outfit.colors) {
          const d = document.createElement("span");
          d.className = "color-dot-mini";
          d.style.backgroundColor = col;
          dots.appendChild(d);
        }
      }
      const spark = document.createElement("span");
      spark.textContent = "✨";
      spark.style.fontSize = "11px";
      top.append(dots, spark);

      const title = document.createElement("div");
      title.className = "combo-card-title";
      title.textContent = combo.title;

      const sub = document.createElement("div");
      sub.className = "combo-card-sub";
      sub.textContent = combo.subtitle;

      card.append(top, title, sub);
      card.onclick = () => {
        setActiveOutfitId(combo.outfitId);
        accSet.clear();
        for (const a of combo.accessories) accSet.add(a);
        state.themeId = combo.themeId;
        if (combo.styleId) {
          state.styleId = combo.styleId;
          state.isPlaying = true;
        }
        audio.playScore();
        renderStyleCards();
        renderThemeChips();
        renderWardrobe();
        updateHud();
        showToast(`✨ ${combo.title} kombini uygulandı!`);
      };
      styleComboStrip.appendChild(card);
    }
  }

  function renderColorFilters() {
    if (!colorFilterStrip) return;
    colorFilterStrip.innerHTML = "";
    for (const cf of COLOR_PALETTE_FILTERS) {
      const btn = document.createElement("button");
      btn.className = "color-chip" + (state.colorFilterId === cf.id ? " selected" : "");

      const pair = document.createElement("span");
      pair.className = "color-dot-pair";
      for (const col of cf.colors.slice(0, 2)) {
        const dot = document.createElement("span");
        dot.className = "color-dot-mini";
        dot.style.backgroundColor = col;
        pair.appendChild(dot);
      }

      const txt = document.createElement("span");
      txt.textContent = cf.title;

      btn.append(pair, txt);
      btn.onclick = () => {
        state.colorFilterId = cf.id;
        audio.playPop();
        renderWardrobe();
      };
      colorFilterStrip.appendChild(btn);
    }
  }

  function renderWardrobe() {
    const activeId = getActiveOutfitId();
    const activeOutfit = findOutfit(activeId);
    if (activeOutfit) {
      activeOutfitBanner.textContent = `Aktif: ${activeOutfit.title} — ${activeOutfit.subtitle}`;
      activeOutfitBanner.classList.remove("hidden");
    } else {
      activeOutfitBanner.classList.add("hidden");
    }

    // Accessories grid
    const accSet = getActiveAccessories();
    accessoryGrid.innerHTML = "";
    for (const acc of JOINT_ACCESSORIES) {
      const btn = document.createElement("button");
      btn.className = "prop-btn" + (accSet.has(acc.id) ? " selected" : "");
      btn.textContent = `${acc.icon} ${acc.title}`;
      btn.onclick = () => {
        if (accSet.has(acc.id)) accSet.delete(acc.id);
        else accSet.add(acc.id);
        audio.playPop();
        renderWardrobe();
      };
      accessoryGrid.appendChild(btn);
    }

    if (state.wardrobeTab === "ACCESSORIES") return;

    renderStyleCombos();
    renderColorFilters();

    const q = state.wardrobeSearch.trim().toLowerCase();
    const items = OUTFIT_CATALOG.filter(o => {
      if (o.category !== state.wardrobeTab) return false;
      if (!matchesColorPaletteFilter(o, state.colorFilterId)) return false;
      if (!q) return true;
      return o.title.toLowerCase().includes(q) || o.subtitle.toLowerCase().includes(q);
    });

    if (wardrobeMatchCount) {
      wardrobeMatchCount.textContent = `${items.length} seçenek`;
    }

    outfitGrid.innerHTML = "";
    if (items.length === 0) {
      const empty = document.createElement("div");
      empty.className = "helper-note";
      empty.style.gridColumn = "1 / -1";
      empty.textContent = "Bu renk paleti veya aramayla eşleşen kıyafet bulunamadı.";
      outfitGrid.appendChild(empty);
      return;
    }

    for (const item of items) {
      const card = document.createElement("button");
      card.className = "outfit-card" + (item.id === activeId ? " selected" : "");

      const swRow = document.createElement("div");
      swRow.className = "swatch-row";
      for (const col of item.colors) {
        const dot = document.createElement("span");
        dot.className = "swatch-dot";
        dot.style.backgroundColor = col;
        swRow.appendChild(dot);
      }

      const titleEl = document.createElement("div");
      titleEl.className = "outfit-title";
      titleEl.textContent = item.title;

      const subEl = document.createElement("div");
      subEl.className = "outfit-sub";
      subEl.textContent = item.subtitle;

      card.append(swRow, titleEl, subEl);
      card.onclick = () => {
        setActiveOutfitId(item.id === activeId ? null : item.id);
        audio.playPop();
        renderWardrobe();
        showToast(item.id === activeId ? "Orijinal kıyafete dönüldü" : `${item.title} giydirildi!`);
      };
      outfitGrid.appendChild(card);
    }
  }

  function renderForceTools() {
    forceToolGrid.innerHTML = "";
    for (const t of FORCE_TOOLS) {
      const btn = document.createElement("button");
      btn.className = "prop-btn" + (state.forceTool === t.id ? " selected" : "");
      btn.textContent = `${t.icon} ${t.title}`;
      btn.onclick = () => {
        state.forceTool = t.id;
        audio.playPop();
        renderForceTools();
        updateHud();
      };
      forceToolGrid.appendChild(btn);
    }
  }

  function renderPropsButtons() {
    propGrid.innerHTML = "";
    for (const p of STAGE_PROP_TYPES) {
      const btn = document.createElement("button");
      btn.className = "prop-btn";
      btn.textContent = `${p.icon} ${p.title}`;
      btn.onclick = () => {
        const rect = stageCanvas.parentElement.getBoundingClientRect();
        propsEngine.addProp(p.id, rect.width, rect.height);
        audio.playPop();
        showToast(`${p.title} sahneye eklendi`);
      };
      propGrid.appendChild(btn);
    }
  }

  function renderMiniGames() {
    miniGameList.innerHTML = "";
    for (const g of MINI_GAME_MODES) {
      const card = document.createElement("button");
      card.className = "minigame-card" + (miniGame.mode === g.id ? " selected" : "");
      const left = document.createElement("div");
      const title = document.createElement("strong");
      title.textContent = `${g.icon} ${g.title}`;
      const sub = document.createElement("small");
      sub.textContent = g.subtitle;
      left.append(title, sub);

      const badge = document.createElement("span");
      badge.className = "minigame-badge";
      badge.textContent = `Rekor: ${miniGame.highScores[g.id] || 0}`;

      card.append(left, badge);
      card.onclick = () => {
        if (miniGame.mode === g.id) {
          miniGame.stop();
          showToast("Mini oyun kapatıldı");
        } else {
          const rect = stageCanvas.parentElement.getBoundingClientRect();
          miniGame.start(g.id, rect.width, rect.height);
          selectStyle("RAGDOLL");
          state.forceTool = "GRAB";
          renderForceTools();
          showToast(`${g.title} başladı!`);
        }
        renderMiniGames();
        updateHud();
      };
      miniGameList.appendChild(card);
    }
  }

  function renderPosePacks() {
    posePackList.innerHTML = "";
    if (state.posePacks.length === 0) {
      const empty = document.createElement("div");
      empty.className = "helper-note";
      empty.textContent = "Özel Sekans modunda en az 2 poz ekleyip buraya kaydedebilirsiniz.";
      posePackList.appendChild(empty);
      return;
    }
    for (const pack of state.posePacks) {
      const row = document.createElement("div");
      row.className = "pack-item";

      const label = document.createElement("span");
      label.textContent = `${pack.name} (${pack.keyframes.length} poz)`;

      const actions = document.createElement("div");
      actions.className = "pack-actions";

      const loadBtn = document.createElement("button");
      loadBtn.className = "chip selected";
      loadBtn.textContent = "Yükle";
      loadBtn.onclick = () => {
        state.customKeyframes = JSON.parse(JSON.stringify(pack.keyframes));
        state.styleId = "CUSTOM_LOOP";
        state.isPoseCapture = false;
        state.isPlaying = true;
        renderStyleCards();
        updateHud();
        showToast(`"${pack.name}" oynatılıyor`);
      };

      const delBtn = document.createElement("button");
      delBtn.className = "chip";
      delBtn.textContent = "✕";
      delBtn.onclick = () => {
        state.posePacks = PoseLibraryStore.deletePack(pack.id);
        renderPosePacks();
      };

      actions.append(loadBtn, delBtn);
      row.append(label, actions);
      posePackList.appendChild(row);
    }
  }

  function updateHud() {
    const s = ANIMATION_STYLES.find(x => x.id === state.styleId) || ANIMATION_STYLES[0];
    activeStyleSub.textContent = `${s.title} • ${s.subtitle}`;
    statusDot.classList.toggle("paused", !state.isPlaying);
    document.getElementById("btnPlayPause").title = state.isPlaying ? "Duraklat" : "Oynat";
    document.getElementById("playIcon").textContent = state.isPlaying ? "⏸" : "▶";

    document.getElementById("chkSkeleton").checked = state.showSkeleton;
    document.getElementById("chkSlowMo").checked = state.slowMotion;
    document.getElementById("btnSlowMo").classList.toggle("active", state.slowMotion);
    document.getElementById("chkTrails").checked = state.showTrails;
    document.getElementById("chkBeatSync").checked = state.beatSync;
    document.getElementById("bpmWrap").classList.toggle("hidden", !state.beatSync);

    const toolObj = FORCE_TOOLS.find(t => t.id === state.forceTool) || FORCE_TOOLS[0];
    document.getElementById("railToolIcon").textContent = toolObj.icon;
    document.getElementById("btnCycleTool").title = `Aktif Araç: ${toolObj.title}`;

    // Pin HUD
    const totalPins = primaryEngine.pinnedJoints.size + (state.hasSecondPuppet ? secondaryEngine.pinnedJoints.size : 0);
    pinHud.classList.toggle("hidden", totalPins === 0);
    pinCountLabel.textContent = `📌 ${totalPins} İğne`;

    // Mini-game HUD
    if (miniGame.mode) {
      const gm = MINI_GAME_MODES.find(m => m.id === miniGame.mode);
      miniGameHud.classList.remove("hidden");
      miniGameTitle.textContent = gm ? `${gm.icon} ${gm.title}` : "Oyun";
      miniGameScore.textContent = String(miniGame.score);
      miniGameHigh.textContent = `Rekor: ${miniGame.highScores[miniGame.mode] || 0}`;
    } else {
      miniGameHud.classList.add("hidden");
    }

    const isCustom = state.styleId === "CUSTOM_LOOP";
    customBar.classList.toggle("hidden", !isCustom);
    stageHint.style.display = isCustom ? "none" : "block";
    if (state.forceTool === "PIN") stageHint.textContent = "Eklemlere dokunarak ipe asın veya çözün";
    else if (state.forceTool === "WIND") stageHint.textContent = "Sahnede basılı tutarak rüzgar estirin";
    else if (state.forceTool === "BLACK_HOLE") stageHint.textContent = "Sahnede basılı tutarak çekim alanı açın";
    else if (state.forceTool === "SHOCKWAVE") stageHint.textContent = "Şok dalgası patlatmak için sahneye dokunun";
    else stageHint.textContent = s.purePhysics ? "Kişiyi fare veya parmakla yakalayıp fırlatın" : "Canlı animasyon sırasında bile yakalayıp çekebilirsiniz";

    if (isCustom) {
      customPoseCount.textContent = `Kayıtlı Poz: ${state.customKeyframes.length} / 8`;
      btnCustomAdd.style.display = state.isPoseCapture ? "inline-flex" : "none";
      btnCustomToggle.textContent = state.isPoseCapture ? "▶ Oynat" : "✋ Pozla";
      btnCustomClear.style.display = state.customKeyframes.length > 0 ? "inline-flex" : "none";
    }

    document.getElementById("btnToggleSecondPuppet").textContent = state.hasSecondPuppet ? "✕ 2. Kuklayı Kaldır" : "👯 2. Kukla Ekle";
    document.getElementById("btnLoadSecondPhoto").classList.toggle("hidden", !state.hasSecondPuppet);
    updatePuppetSlotUI();
  }

  function selectStyle(styleId) {
    state.styleId = styleId;
    state.isPlaying = true;
    if (styleId === "CUSTOM_LOOP") {
      state.isPoseCapture = state.customKeyframes.length < 2;
      if (state.isPoseCapture) state.showSkeleton = true;
    }
    if (styleId === "RAGDOLL") {
      primaryEngine.gentleRelease();
      if (state.hasSecondPuppet) secondaryEngine.gentleRelease();
    }
    renderStyleCards();
    updateHud();
  }

  // ===== RESIZE & CONFIGURE =====
  function reconfigureEngines(forceReset = false) {
    const rect = stageCanvas.parentElement.getBoundingClientRect();
    const off1 = state.hasSecondPuppet ? -0.22 : 0;
    if (state.assets) {
      primaryEngine.configure(
        state.assets.rig,
        state.assets.sourceCanvas.width,
        state.assets.sourceCanvas.height,
        rect.width,
        rect.height,
        forceReset,
        off1
      );
    }
    if (state.hasSecondPuppet && state.secondaryAssets) {
      secondaryEngine.configure(
        state.secondaryAssets.rig,
        state.secondaryAssets.sourceCanvas.width,
        state.secondaryAssets.sourceCanvas.height,
        rect.width,
        rect.height,
        forceReset,
        0.22
      );
    }
  }

  function resizeStage() {
    const rect = stageCanvas.parentElement.getBoundingClientRect();
    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    stageCanvas.width = Math.max(100, Math.round(rect.width * dpr));
    stageCanvas.height = Math.max(100, Math.round(rect.height * dpr));
    stageCtx.setTransform(dpr, 0, 0, dpr, 0, 0);
    reconfigureEngines(false);
  }
  window.addEventListener("resize", resizeStage);

  // ===== POINTER INTERACTIONS (GRAB / PIN / WIND / BLACK_HOLE / SHOCKWAVE) =====
  function getCanvasPos(canvas, ev) {
    const rect = canvas.getBoundingClientRect();
    return { x: ev.clientX - rect.left, y: ev.clientY - rect.top };
  }

  let activeGrabEngine = null;

  stageCanvas.addEventListener("pointerdown", (ev) => {
    stageCanvas.setPointerCapture(ev.pointerId);
    const p = getCanvasPos(stageCanvas, ev);
    const activeEngines = state.hasSecondPuppet ? [primaryEngine, secondaryEngine] : [primaryEngine];

    if (state.forceTool === "SHOCKWAVE") {
      propsEngine.addShockwave(p.x, p.y, "#FF6B35");
      propsEngine.addBurst(p.x, p.y - 20, "BOOM!", "#FF6B35");
      for (const eng of activeEngines) eng.applyRadialForce(p.x, p.y, 2900, 380);
      audio.playWhoosh();
      return;
    }

    if (state.forceTool === "WIND" || state.forceTool === "BLACK_HOLE") {
      propsEngine.activeForceField = { type: state.forceTool, x: p.x, y: p.y };
      audio.playWhoosh();
      return;
    }

    if (state.forceTool === "PIN") {
      for (const eng of activeEngines) {
        const res = eng.togglePinNearest(p.x, p.y, 110);
        if (res) {
          audio.playPop();
          updateHud();
          showToast(res.pinned ? "Eklem ipe asıldı" : "İğne kaldırıldı");
          break;
        }
      }
      return;
    }

    // Default GRAB: pick closest joint across active puppets
    let bestEng = null, bestD = 145;
    for (const eng of activeEngines) {
      if (!eng.isInitialized()) continue;
      for (const pt of Object.values(eng.particles)) {
        const d = Math.hypot(pt.x - p.x, pt.y - p.y);
        if (d < bestD) { bestD = d; bestEng = eng; }
      }
    }
    if (bestEng) {
      activeGrabEngine = bestEng;
      bestEng.grabNearest(p.x, p.y, 145);
    }
  });

  stageCanvas.addEventListener("pointermove", (ev) => {
    const p = getCanvasPos(stageCanvas, ev);
    if (propsEngine.activeForceField) {
      propsEngine.activeForceField.x = p.x;
      propsEngine.activeForceField.y = p.y;
      return;
    }
    if (activeGrabEngine && activeGrabEngine.grabbedJoint) {
      activeGrabEngine.drag(p.x, p.y);
    }
  });

  const endPointer = () => {
    propsEngine.activeForceField = null;
    if (activeGrabEngine) {
      activeGrabEngine.release();
      activeGrabEngine = null;
    }
  };
  stageCanvas.addEventListener("pointerup", endPointer);
  stageCanvas.addEventListener("pointercancel", endPointer);

  // ===== LOAD SAMPLE & USER PHOTOS =====
  function loadSampleImage() {
    const img = new Image();
    img.onload = () => {
      const srcCanvas = PhotoRigProcessor.scaleImageToCanvas(img, 860);
      state.draftCanvas = srcCanvas;
      state.draftRig = JSON.parse(JSON.stringify(DEFAULT_SAMPLE_RIG));
      state.draftRemoveBg = false;
      state.assets = PhotoRigProcessor.buildPuppetAssets(srcCanvas, state.draftRig, false);
      if (!state.secondaryAssets) state.secondaryAssets = state.assets;
      reconfigureEngines(true);
      showToast("Örnek Model stüdyoya hazır");
    };
    img.src = window.KUKLA_DEFAULT_SAMPLE_URI || "assets/sample.png";
  }

  function handlePhotoUpload(file, forSecond) {
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      const img = new Image();
      img.onload = () => {
        const srcCanvas = PhotoRigProcessor.scaleImageToCanvas(img, 860);
        state.draftCanvas = srcCanvas;
        state.draftRig = PhotoRigProcessor.autoEstimateRig(srcCanvas);
        state.draftRemoveBg = true;
        state.draftForSecond = forSecond;
        openRigEditor();
      };
      img.src = reader.result;
    };
    reader.readAsDataURL(file);
  }

  photoInput.addEventListener("change", (ev) => {
    handlePhotoUpload(ev.target.files && ev.target.files[0], false);
    photoInput.value = "";
  });

  secondPhotoInput.addEventListener("change", (ev) => {
    handlePhotoUpload(ev.target.files && ev.target.files[0], true);
    secondPhotoInput.value = "";
  });

  // ===== RIG EDITOR MODAL =====
  let rigActiveJoint = null;
  let rigLayout = { ox: 0, oy: 0, dw: 100, dh: 100 };

  function openRigEditor() {
    if (!state.draftCanvas && state.assets) {
      state.draftCanvas = state.assets.sourceCanvas;
      state.draftRig = JSON.parse(JSON.stringify(state.assets.rig));
      state.draftRemoveBg = state.assets.removeBackground;
      state.draftForSecond = false;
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

  // ===== 5-SECOND ANIMATED VIDEO CLIP RECORDER (MediaRecorder WebM) =====
  function startClipRecording() {
    if (state.isRecording) return;
    if (typeof stageCanvas.captureStream !== "function" || typeof MediaRecorder === "undefined") {
      showToast("Tarayıcınız canlı video kaydını desteklemiyor.");
      return;
    }
    try {
      const stream = stageCanvas.captureStream(30);
      const mime = MediaRecorder.isTypeSupported("video/webm;codecs=vp9")
        ? "video/webm;codecs=vp9"
        : (MediaRecorder.isTypeSupported("video/webm") ? "video/webm" : "");
      const recorder = mime ? new MediaRecorder(stream, { mimeType: mime }) : new MediaRecorder(stream);
      const chunks = [];
      recorder.ondataavailable = (e) => { if (e.data && e.data.size > 0) chunks.push(e.data); };
      recorder.onstop = () => {
        state.isRecording = false;
        recHud.classList.add("hidden");
        document.getElementById("btnRecordClip").classList.remove("recording");
        const blob = new Blob(chunks, { type: mime || "video/webm" });
        const url = URL.createObjectURL(blob);
        const a = document.createElement("a");
        a.href = url;
        a.download = `kuklalab_klip_${Date.now()}.webm`;
        a.click();
        setTimeout(() => URL.revokeObjectURL(url), 4000);
        showToast("5 saniyelik animasyon klibi indirildi!");
      };

      state.isRecording = true;
      recHud.classList.remove("hidden");
      document.getElementById("btnRecordClip").classList.add("recording");
      recorder.start();
      const startMs = performance.now();
      const iv = setInterval(() => {
        const rem = Math.max(0, 5.0 - (performance.now() - startMs) / 1000);
        recTimerLabel.textContent = `Kayıt: ${rem.toFixed(1)}s`;
        if (rem <= 0) {
          clearInterval(iv);
          if (recorder.state !== "inactive") recorder.stop();
        }
      }, 100);
    } catch (err) {
      state.isRecording = false;
      recHud.classList.add("hidden");
      showToast("Klip kaydı başlatılamadı: " + err.message);
    }
  }

  // ===== OPTIONAL USER-KEY GEMINI AI RENDER =====
  async function runOptionalAiRender(mode) {
    if (state.aiBusy) return;
    if (!WebAiHelper.getApiKey()) {
      showToast("İsteğe bağlı AI render için Fizik sekmesine kendi Gemini API anahtarınızı girebilirsiniz.");
      return;
    }
    const targetAssets = (state.activePuppetSlot === 1 && state.hasSecondPuppet) ? state.secondaryAssets : state.assets;
    if (!targetAssets) return;

    let prompt = WebAiHelper.buildAPosePrompt();
    if (mode === "OUTFIT") {
      const outfit = findOutfit(getActiveOutfitId());
      if (!outfit) {
        showToast("Önce bir kıyafet veya kostüm seçin");
        return;
      }
      prompt = WebAiHelper.buildOutfitPrompt(outfit);
    }

    state.aiBusy = true;
    showToast("AI render çalışıyor, lütfen bekleyin...");
    try {
      const renderedCanvas = await WebAiHelper.renderImageWithGemini(targetAssets.sourceCanvas, prompt);
      const rig = PhotoRigProcessor.autoEstimateRig(renderedCanvas);
      const built = PhotoRigProcessor.buildPuppetAssets(renderedCanvas, rig, true);
      if (state.activePuppetSlot === 1 && state.hasSecondPuppet) {
        state.secondaryAssets = built;
        if (mode === "OUTFIT") state.secondaryOutfitId = null;
      } else {
        state.assets = built;
        if (mode === "OUTFIT") state.primaryOutfitId = null;
      }
      reconfigureEngines(true);
      renderWardrobe();
      showToast("AI fotogerçekçi render tamamlandı!");
    } catch (err) {
      showToast(err.message || "AI render başarısız oldu");
    } finally {
      state.aiBusy = false;
    }
  }

  // ===== WIRE ALL BUTTONS & INPUTS =====
  document.getElementById("btnPickPhoto").onclick = () => photoInput.click();
  document.getElementById("btnSidebarPhoto").onclick = () => photoInput.click();
  document.getElementById("btnLoadSecondPhoto").onclick = () => secondPhotoInput.click();
  document.getElementById("btnEditRig").onclick = () => {
    state.draftForSecond = false;
    if (state.assets) {
      state.draftCanvas = state.assets.sourceCanvas;
      state.draftRig = JSON.parse(JSON.stringify(state.assets.rig));
      state.draftRemoveBg = state.assets.removeBackground;
    }
    openRigEditor();
  };
  document.getElementById("btnRecordClip").onclick = startClipRecording;
  document.getElementById("btnDownloadFrame").onclick = () => {
    const link = document.createElement("a");
    link.download = `kuklalab_${Date.now()}.png`;
    link.href = stageCanvas.toDataURL("image/png");
    link.click();
    showToast("Kare PNG olarak indirildi");
  };

  document.getElementById("btnRigClose").onclick = closeRigEditor;
  document.getElementById("btnRigAutoFit").onclick = () => {
    if (!state.draftCanvas) return;
    state.draftRig = PhotoRigProcessor.autoEstimateRig(state.draftCanvas);
    drawRigEditor();
    showToast("Eklemler silüete göre hizalandı");
  };
  document.getElementById("chkRigRemoveBg").onchange = (e) => { state.draftRemoveBg = e.target.checked; };
  document.getElementById("btnRigApply").onclick = () => {
    if (!state.draftCanvas) return;
    const built = PhotoRigProcessor.buildPuppetAssets(state.draftCanvas, state.draftRig, state.draftRemoveBg);
    if (state.draftForSecond) {
      state.secondaryAssets = built;
      state.hasSecondPuppet = true;
    } else {
      state.assets = built;
    }
    reconfigureEngines(true);
    closeRigEditor();
    updateHud();
    showToast("Kukla güncellendi!");
  };

  // Wardrobe toolbar
  document.getElementById("wardrobeSearch").oninput = (e) => {
    state.wardrobeSearch = e.target.value;
    renderWardrobe();
  };
  document.getElementById("btnRandomOutfit").onclick = () => {
    const basePool = state.wardrobeTab === "ACCESSORIES"
      ? OUTFIT_CATALOG
      : OUTFIT_CATALOG.filter(o => o.category === state.wardrobeTab);
    const filteredPool = basePool.filter(o => matchesColorPaletteFilter(o, state.colorFilterId));
    const pool = filteredPool.length > 0 ? filteredPool : basePool;
    const pick = pool[Math.floor(Math.random() * pool.length)];
    if (pick) {
      setActiveOutfitId(pick.id);
      audio.playPop();
      renderWardrobe();
      showToast(`🎲 ${pick.title} seçildi!`);
    }
  };
  document.getElementById("btnResetOutfit").onclick = () => {
    setActiveOutfitId(null);
    audio.playPop();
    renderWardrobe();
    showToast("Orijinal kıyafete dönüldü");
  };
  document.getElementById("btnAiOutfitRender").onclick = () => runOptionalAiRender("OUTFIT");
  document.getElementById("btnAiAPose").onclick = () => runOptionalAiRender("APOSE");

  // Right Action Rail
  document.getElementById("btnPlayPause").onclick = () => { state.isPlaying = !state.isPlaying; updateHud(); };
  document.getElementById("btnSlowMo").onclick = () => { state.slowMotion = !state.slowMotion; audio.playPop(); updateHud(); };
  document.getElementById("btnCycleTool").onclick = () => {
    const idx = FORCE_TOOLS.findIndex(t => t.id === state.forceTool);
    state.forceTool = FORCE_TOOLS[(idx + 1) % FORCE_TOOLS.length].id;
    audio.playPop();
    renderForceTools();
    updateHud();
    showToast(`Araç: ${FORCE_TOOLS.find(t => t.id === state.forceTool).title}`);
  };
  document.getElementById("btnJump").onclick = () => {
    primaryEngine.jump();
    if (state.hasSecondPuppet) secondaryEngine.jump();
    audio.playBounce();
  };
  document.getElementById("btnTumble").onclick = () => {
    primaryEngine.tumble();
    if (state.hasSecondPuppet) secondaryEngine.tumble();
    audio.playWhoosh();
  };
  document.getElementById("btnReset").onclick = () => {
    primaryEngine.resetPose();
    if (state.hasSecondPuppet) secondaryEngine.resetPose();
    updateHud();
  };

  // HUD pill actions
  document.getElementById("btnClearPins").onclick = () => {
    primaryEngine.clearPins();
    secondaryEngine.clearPins();
    audio.playPop();
    updateHud();
    showToast("Tüm ipler çözüldü");
  };
  document.getElementById("btnExitMiniGame").onclick = () => {
    miniGame.stop();
    renderMiniGames();
    updateHud();
  };

  // Dual puppet & Props
  document.getElementById("btnToggleSecondPuppet").onclick = () => {
    state.hasSecondPuppet = !state.hasSecondPuppet;
    if (state.hasSecondPuppet && !state.secondaryAssets) {
      state.secondaryAssets = state.assets;
      if (!state.secondaryOutfitId) state.secondaryOutfitId = "CYBER_NEON";
    }
    if (!state.hasSecondPuppet) state.activePuppetSlot = 0;
    reconfigureEngines(true);
    renderWardrobe();
    updateHud();
    showToast(state.hasSecondPuppet ? "2. Kukla sahneye katıldı!" : "Tek kukla moduna dönüldü");
  };
  document.getElementById("btnClearProps").onclick = () => {
    propsEngine.clearAll();
    audio.playPop();
    showToast("Sahne objeleri temizlendi");
  };

  // Physics & Audio sliders / toggles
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
  document.getElementById("chkSlowMo").onchange = (e) => { state.slowMotion = e.target.checked; updateHud(); };
  document.getElementById("chkSound").onchange = (e) => { audio.muted = !e.target.checked; };
  document.getElementById("chkBeatSync").onchange = (e) => { state.beatSync = e.target.checked; updateHud(); };
  document.getElementById("rngBpm").oninput = (e) => {
    state.bpm = parseInt(e.target.value, 10);
    document.getElementById("valBpm").textContent = `${state.bpm} BPM`;
  };
  document.getElementById("chkTrails").onchange = (e) => { state.showTrails = e.target.checked; };
  document.getElementById("chkSkeleton").onchange = (e) => { state.showSkeleton = e.target.checked; updateHud(); };
  document.getElementById("btnLoadDefault").onclick = () => loadSampleImage();

  // Optional Gemini API Key storage (strictly browser localStorage)
  const keyInput = document.getElementById("inputGeminiKey");
  keyInput.value = WebAiHelper.getApiKey();
  document.getElementById("btnSaveGeminiKey").onclick = () => {
    WebAiHelper.setApiKey(keyInput.value);
    showToast(keyInput.value.trim() ? "API anahtarı yalnızca bu tarayıcıya kaydedildi" : "API anahtarı temizlendi");
  };

  // Custom Keyframes & Pose Library
  btnCustomAdd.onclick = () => {
    const offsets = primaryEngine.captureNormalizedOffsets();
    const idx = state.customKeyframes.length + 1;
    const dur = parseFloat(document.getElementById("selPoseDur").value) || 0.75;
    const easing = document.getElementById("selPoseEasing").value || "SMOOTH";
    state.customKeyframes = [...state.customKeyframes, { label: `Poz ${idx}`, offsets, durationSec: dur, easing }].slice(-8);
    audio.playPop();
    updateHud();
    showToast(`Poz ${idx} (${dur}s) kaydedildi`);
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
  document.getElementById("btnSavePosePack").onclick = () => {
    if (state.customKeyframes.length < 2) {
      showToast("Kaydetmek için Özel Sekans'ta en az 2 poz ekleyin");
      return;
    }
    const nameEl = document.getElementById("posePackName");
    state.posePacks = PoseLibraryStore.savePack(nameEl.value, state.customKeyframes);
    nameEl.value = "";
    renderPosePacks();
    showToast("Poz paketi kütüphaneye kaydedildi!");
  };

  // ===== MAIN 60FPS LOOP =====
  let lastTs = 0;
  function tick(ts) {
    const dt = lastTs === 0 ? 0.016 : clamp((ts - lastTs) / 1000, 0.004, 0.04);
    lastTs = ts;
    const rect = stageCanvas.parentElement.getBoundingClientRect();

    // Beat Sync pulse & speed alignment
    let effectiveSpeed = state.speed;
    if (state.beatSync && state.isPlaying) {
      const beatInterval = 60 / state.bpm;
      state.beatAccumSec += dt;
      state.beatEnergy = Math.max(0, state.beatEnergy - dt * 3.8);
      if (state.beatAccumSec >= beatInterval) {
        state.beatAccumSec -= beatInterval;
        state.beatEnergy = 1.0;
        audio.playBeatKick();
      }
      effectiveSpeed = state.speed * (state.bpm / 118);
    } else {
      state.beatEnergy = Math.max(0, state.beatEnergy - dt * 5);
    }

    const simOpts = {
      styleId: state.styleId,
      isPlaying: state.isPlaying,
      slowMotion: state.slowMotion,
      speed: effectiveSpeed,
      gravity: state.gravity,
      bounciness: state.bounciness,
      customKeyframes: state.customKeyframes,
      isPoseCapture: state.isPoseCapture
    };

    const activeEngines = [];
    if (state.assets && primaryEngine.isInitialized()) {
      primaryEngine.step(dt, simOpts);
      if (primaryEngine.lastImpactStrength > 0.35) audio.playImpact(primaryEngine.lastImpactStrength);
      activeEngines.push(primaryEngine);
    }
    if (state.hasSecondPuppet && state.secondaryAssets && secondaryEngine.isInitialized()) {
      secondaryEngine.step(dt, simOpts);
      primaryEngine.collideWithOther(secondaryEngine);
      if (secondaryEngine.lastImpactStrength > 0.35) audio.playImpact(secondaryEngine.lastImpactStrength);
      activeEngines.push(secondaryEngine);
    }

    // Props & Mini-Game update
    const simDt = state.slowMotion ? dt * 0.25 : dt;
    propsEngine.step(simDt, rect.width, rect.height, activeEngines, audio);
    if (miniGame.mode && primaryEngine.isInitialized()) {
      const prevScore = miniGame.score;
      miniGame.step(simDt, rect.width, rect.height, primaryEngine, propsEngine, audio);
      if (miniGame.score !== prevScore) {
        miniGameScore.textContent = String(miniGame.score);
        miniGameHigh.textContent = `Rekor: ${miniGame.highScores[miniGame.mode] || 0}`;
        renderMiniGames();
      }
    }

    // Render complete stage
    const puppetsToDraw = [];
    if (state.assets && primaryEngine.isInitialized()) {
      puppetsToDraw.push({
        assets: state.assets,
        engine: primaryEngine,
        outfit: findOutfit(state.primaryOutfitId),
        accessories: state.primaryAccessories,
        trailColor: "#2DD4BF"
      });
    }
    if (state.hasSecondPuppet && state.secondaryAssets && secondaryEngine.isInitialized()) {
      puppetsToDraw.push({
        assets: state.secondaryAssets,
        engine: secondaryEngine,
        outfit: findOutfit(state.secondaryOutfitId),
        accessories: state.secondaryAccessories,
        trailColor: "#FF6B35"
      });
    }

    StageRenderer.drawStage(stageCtx, rect.width, rect.height, state.themeId, puppetsToDraw, {
      propsEngine,
      miniGame,
      showSkeleton: state.showSkeleton,
      showTrails: state.showTrails,
      beatEnergy: state.beatEnergy
    });

    requestAnimationFrame(tick);
  }

  // Pure-JS SHA-256 so passcode check works offline (file://) and over HTTPS alike
  function sha256Hex(ascii) {
    const rightRotate = (v, a) => (v >>> a) | (v << (32 - a));
    const maxWord = Math.pow(2, 32);
    let result = "";
    const words = [];
    const asciiBitLength = ascii.length * 8;
    const hash = [];
    const k = [];
    let primeCounter = 0;
    const isComposite = {};
    for (let candidate = 2; primeCounter < 64; candidate++) {
      if (!isComposite[candidate]) {
        for (let i = 0; i < 313; i += candidate) isComposite[i] = candidate;
        hash[primeCounter] = (Math.pow(candidate, 0.5) * maxWord) | 0;
        k[primeCounter++] = (Math.pow(candidate, 1 / 3) * maxWord) | 0;
      }
    }
    ascii += "\x80";
    while (ascii.length % 64 - 56) ascii += "\x00";
    for (let i = 0; i < ascii.length; i++) {
      const j = ascii.charCodeAt(i);
      words[i >> 2] |= j << ((3 - i) % 4) * 8;
    }
    words[words.length] = (asciiBitLength / maxWord) | 0;
    words[words.length] = asciiBitLength;
    for (let j = 0; j < words.length;) {
      const w = words.slice(j, (j += 16));
      const oldHash = hash.slice(0);
      for (let i = 0; i < 64; i++) {
        const w15 = w[i - 15], w2 = w[i - 2];
        const a = hash[0], e = hash[4];
        const temp1 = hash[7] + (rightRotate(e, 6) ^ rightRotate(e, 11) ^ rightRotate(e, 25)) + ((e & hash[5]) ^ ((~e) & hash[6])) + k[i] + (w[i] = (i < 16) ? w[i] : (w[i - 16] + (rightRotate(w15, 7) ^ rightRotate(w15, 18) ^ (w15 >>> 3)) + w[i - 7] + (rightRotate(w2, 17) ^ rightRotate(w2, 19) ^ (w2 >>> 10))) | 0);
        const temp2 = (rightRotate(a, 2) ^ rightRotate(a, 13) ^ rightRotate(a, 22)) + ((a & hash[1]) ^ (a & hash[2]) ^ (hash[1] & hash[2]));
        hash.unshift((temp1 + temp2) | 0);
        hash[4] = (hash[4] + temp1) | 0;
        hash.pop();
      }
      for (let i = 0; i < 8; i++) hash[i] = (hash[i] + oldHash[i]) | 0;
    }
    for (let i = 0; i < 8; i++) {
      for (let j = 3; j + 1; j--) {
        const b = (hash[i] >> (j * 8)) & 255;
        result += ((b < 16) ? 0 : "") + b.toString(16);
      }
    }
    return result;
  }

  let hasBooted = false;
  function bootStudio() {
    if (hasBooted) return;
    hasBooted = true;
    renderStyleCards();
    renderThemeChips();
    renderWardrobe();
    renderForceTools();
    renderPropsButtons();
    renderMiniGames();
    renderPosePacks();
    updateHud();
    resizeStage();
    loadSampleImage();
    requestAnimationFrame(tick);
  }

  // Passcode Gate Controller (requires passcode before opening the web studio)
  const EXPECTED_HASH = "007cb94b641101dfe2f06b0c1017b70588a893af4546b3645d5a40db42e08b0d";
  const authGate = document.getElementById("authGate");
  const authForm = document.getElementById("authForm");
  const authInput = document.getElementById("authPasswordInput");
  const authError = document.getElementById("authError");
  const btnToggleAuthVis = document.getElementById("btnToggleAuthVis");

  if (btnToggleAuthVis && authInput) {
    btnToggleAuthVis.onclick = () => {
      const showing = authInput.type === "text";
      authInput.type = showing ? "password" : "text";
      btnToggleAuthVis.textContent = showing ? "👁" : "🙈";
    };
  }

  if (authForm && authInput && authGate) {
    authInput.addEventListener("input", () => authError.classList.add("hidden"));
    authForm.addEventListener("submit", (ev) => {
      ev.preventDefault();
      const entered = (authInput.value || "").trim();
      if (sha256Hex(entered) === EXPECTED_HASH) {
        authError.classList.add("hidden");
        document.body.classList.remove("app-locked");
        authGate.classList.add("hidden");
        authInput.value = "";
        bootStudio();
      } else {
        authError.classList.remove("hidden");
        authForm.classList.remove("shake");
        void authForm.offsetWidth;
        authForm.classList.add("shake");
        authInput.select();
      }
    });
  } else {
    document.body.classList.remove("app-locked");
    bootStudio();
  }
})();
