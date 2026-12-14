/* Original Audio Everything Pro presets; no community preset or texture collection is bundled. */
(() => {
  'use strict';
  const canvas = document.getElementById('screen');
  const status = document.getElementById('status');
  const samples = new Uint8Array(1024).fill(128);
  const audioLevels = { timeByteArray: samples, timeByteArrayL: samples, timeByteArrayR: samples };
  const identity = a => a;
  const clamp = (n, a, b) => Math.min(b, Math.max(a, n));
  const make = (baseVals, frame, pixel, shapes = []) => ({
    baseVals, init_eqs: identity, frame_eqs: frame, pixel_eqs: pixel,
    waves: Array.from({ length: 4 }, () => ({ baseVals: { enabled: 0 } })),
    shapes: Array.from({ length: 4 }, (_, i) => shapes[i] || { baseVals: { enabled: 0 } }),
    warp: '', comp: ''
  });
  const shape = (baseVals, frame_eqs) => ({
    baseVals: { enabled: 1, num_inst: 1, additive: 1, textured: 0, ...baseVals },
    init_eqs: identity, frame_eqs
  });

  // Each factory returns a new object: Butterchurn merges defaults into presets in place.
  const programs = [
    () => make({ decay: .94, gammaadj: 1.18, wave_mode: 0, wave_a: .59,
      wave_scale: 1.24, wave_r: .07, wave_g: .64, wave_b: 1, additivewave: 1, wave_thick: 1 },
    a => {
      a.zoom = 1.013 + .017 * clamp(a.bass_att, 0, 2);
      a.rot = .023 * Math.sin(a.time * .35);
      a.warp = .13 + .08 * clamp(a.mid, 0, 2);
      a.wave_r = .17 + .13 * Math.sin(a.time * .51);
      return a;
    }, a => { a.rot += .023 * a.rad; return a; },
    [shape({ sides: 5, rad: .18, r: .12, g: .48, b: 1, a: .12,
      r2: .01, g2: .13, b2: 1, a2: 0, border_r: .12, border_g: .65, border_b: 1, border_a: .32 },
    a => { a.ang = a.time * .33; a.rad = .13 + .05 * clamp(a.bass, 0, 2); return a; })]),

    () => make({ decay: .88, gammaadj: 1.26, wave_mode: 7, wave_a: .82,
      wave_r: 1, wave_g: .22, wave_b: .065, wave_scale: 1.22,
      wave_smoothing: .44, additivewave: 1, wave_thick: 1 },
    a => {
      a.zoom = .985 - .008 * clamp(a.bass_att, 0, 2);
      a.rot = -.012;
      a.wave_y = .5 + .08 * Math.sin(a.time * .7);
      a.wave_g = .24 + .18 * Math.sin(a.time * .68);
      return a;
    }, a => { a.dy += .012 * Math.sin(10 * a.x + a.time); return a; }),

    () => make({ decay: .96, gammaadj: 1.22, wave_mode: 2, wave_a: .62,
      wave_r: .63, wave_g: .29, wave_b: 1, wave_scale: .94, additivewave: 1, wave_dots: 1 },
    a => {
      a.zoom = 1.014 + .01 * Math.cos(a.time * .62);
      a.rot = .029 + .015 * clamp(a.treb_att, 0, 2);
      a.warp = .25;
      a.wave_x = .5 + .16 * Math.cos(a.time * .53);
      a.wave_y = .5 + .13 * Math.sin(a.time * .81);
      return a;
    }, a => { a.rot += .08 * Math.sin(a.rad * 4 + a.time * .28); return a; },
    [shape({ sides: 6, rad: .17, r: .25, g: .05, b: .85, a: .18,
      r2: .8, g2: .1, b2: .65, a2: .04, border_r: .88, border_g: .36, border_b: 1, border_a: .35 },
    a => { a.ang = -.41 * a.time; a.rad = .10 + .035 * clamp(a.mid, 0, 2); return a; })])
  ];

  let viz, runner, audio, lastAudio = -Infinity, lastFrame = 0, running = true;
  let selected = 0;
  const cappedSize = () => {
    const w = Math.max(1, canvas.clientWidth), h = Math.max(1, canvas.clientHeight);
    // CSS pixels can be much smaller than the actual screen on Android. Cap the
    // GPU work without stretching the fixed 300-by-150 default WebGL buffer.
    const scale = Math.min(window.devicePixelRatio || 1, 960 / Math.max(w, h));
    return [Math.max(1, Math.round(w * scale)), Math.max(1, Math.round(h * scale))];
  };
  const fail = message => {
    running = false;
    cancelAnimationFrame(runner);
    runner = 0;
    status.textContent = message;
    status.hidden = false;
    document.body.dataset.state = 'failed';
  };
  const draw = now => {
    runner = 0;
    if (!running || document.hidden || !viz) return;
    if (!lastFrame || now - lastFrame >= 31) {
      if (now - lastAudio > 450) samples.fill(128);
      const elapsedTime = lastFrame ? clamp((now - lastFrame) / 1000, .015, .12) : 1 / 30;
      lastFrame = now;
      try { viz.render({ audioLevels, elapsedTime }); }
      catch (e) { console.error(e.stack); fail('The visualizer couldn’t draw on this device. Close to return to the player.'); return; }
    }
    runner = requestAnimationFrame(draw);
  };
  const schedule = () => { if (!runner && viz && running && !document.hidden) runner = requestAnimationFrame(draw); };
  window.setRunning = on => {
    running = !!on;
    if (!running) { cancelAnimationFrame(runner); runner = 0; lastFrame = 0; }
    else if (document.body.dataset.state !== 'failed') schedule();
  };
  window.audioFrame = b64 => {
    const raw = atob(b64);
    const length = Math.min(raw.length, samples.length);
    if (!length) return;
    for (let i = 0; i < samples.length; i++) {
      samples[i] = clamp(Math.round(128 + (raw.charCodeAt(i % length) - 128) * 1.6), 0, 255);
    }
    lastAudio = performance.now();
  };
  window.setPreset = n => {
    selected = clamp(n | 0, 0, programs.length - 1);
    if (viz && document.body.dataset.state !== 'failed') {
      try { viz.loadPreset(programs[selected](), .8); }
      catch (_) { fail('This visualizer preset couldn’t load.'); }
    }
  };
  window.addEventListener('resize', () => {
    if (viz && document.body.dataset.state !== 'failed') {
      const [width, height] = cappedSize();
      if (canvas.width === width && canvas.height === height) return;
      try {
        canvas.width = width;
        canvas.height = height;
        viz.setRendererSize(width, height);
      }
      catch (_) { fail('Couldn’t resize the visualizer.'); }
    }
  });
  document.addEventListener('visibilitychange', schedule);
  canvas.addEventListener('webglcontextlost', () => fail('The graphics driver stopped the visualizer. Close to return.'));
  try {
    if (!window.butterchurn) throw new Error('Bundle missing');
    audio = new (window.AudioContext || window.webkitAudioContext)();
    const [width, height] = cappedSize();
    canvas.width = width;
    canvas.height = height;
    viz = (window.butterchurn.default || window.butterchurn).createVisualizer(audio, canvas,
      { width, height, pixelRatio: 1, meshWidth: 28, meshHeight: 20 });
    viz.loadPreset(programs[selected](), 0);
    status.hidden = true;
    document.body.dataset.state = 'ready';
    schedule();
  } catch (_) { fail('This Android WebView couldn’t start the visualizer. Close to return to the player.'); }
})();
