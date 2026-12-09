import test from 'node:test';
import assert from 'node:assert/strict';
import { open, assertCleanLoad, closeBrowser } from './support.mjs';

test.after(closeBrowser);

/** What ng2-charts does with the configuration the plugin pushes: new Chart(canvas, config). */
const MAKE = `window.make = (id, mutate) => {
  const config = structuredClone(window.chartConfigs[id]);
  if (mutate) mutate(config);
  config.options = Object.assign({ animation: false, responsive: false }, config.options);
  const canvas = document.getElementById(id);
  canvas.width = 400; canvas.height = 240;
  return (window.charts ??= {})[id] = new Chart(canvas, config);
};
window.painted = (id) => { const c = document.getElementById(id); return c.getContext('2d').getImageData(0, 0, c.width, c.height).data.some((v, i) => i % 4 === 3 && v); };`;

const prepare = async (f) => { await f.page.evaluate(MAKE); };

test('the page loads the declared chart.js 4 and every chart type the plugin serialises constructs and paints', async () => {
  const f = await open('chartjs-charts');
  try {
    assertCleanLoad(f);
    await prepare(f);
    const r = await f.page.evaluate(() => {
      const out = { version: Chart.version, charts: {} };
      for (const id of ['bar', 'barHorizontal', 'line', 'pie', 'doughnut', 'radar', 'polar', 'mixed']) {
        const chart = window.make(id);
        out.charts[id] = { type: chart.config.type, datasets: chart.data.datasets.length, painted: window.painted(id), indexAxis: chart.options.indexAxis,
          metas: chart.data.datasets.map((d, i) => chart.getDatasetMeta(i).type) };
      }
      return out;
    });
    assert.match(r.version, /^4\.\d+\.\d+$/);
    assert.deepEqual(Object.fromEntries(Object.entries(r.charts).map(([k, v]) => [k, v.type])),
      { bar: 'bar', barHorizontal: 'bar', line: 'line', pie: 'pie', doughnut: 'doughnut', radar: 'radar', polar: 'polarArea', mixed: 'bar' });
    for (const [id, c] of Object.entries(r.charts)) assert.ok(c.painted, id + ' must paint its canvas');
    assert.equal(r.charts.barHorizontal.indexAxis, 'y', 'a horizontal bar uses indexAxis in Chart.js 4');
    assert.deepEqual(r.charts.mixed.metas, ['line', 'bar'], 'a mixed chart keeps the type of each dataset');
    assert.deepEqual(f.pageErrors, []);
    assert.deepEqual(f.consoleErrors, []);
  } finally { await f.close(); }
});

test('scales in the Chart.js 3+ shape (one object per scale id) are applied', async () => {
  const f = await open('chartjs-charts');
  try {
    assertCleanLoad(f);
    await prepare(f);
    const r = await f.page.evaluate(() => {
      const chart = window.make('barStackedScaleIds');
      return { xStacked: chart.scales.x.options.stacked, yStacked: chart.scales.y.options.stacked, yMax: chart.scales.y.max, stepSize: chart.scales.y.options.ticks.stepSize, ids: Object.keys(chart.scales) };
    });
    assert.equal(r.xStacked, true);
    assert.equal(r.yStacked, true);
    assert.equal(r.yMax, 10, 'stacked values 5, 8 and 5 with a step of 5 give a top of 10');
    assert.equal(r.stepSize, 5);
    assert.deepEqual(r.ids.sort(), ['x', 'y']);
  } finally { await f.close(); }
});

test('scales in the Chart.js 2 shape (arrays of axes, min/max on the ticks) that the plugin model still serialises', async () => {
  const f = await open('chartjs-charts');
  try {
    assertCleanLoad(f);
    await prepare(f);
    const r = await f.page.evaluate(() => {
      const out = {};
      const stacked = window.make('barStackedAxisArrays');
      out.stacked = { ids: Object.keys(stacked.scales).sort(), yStacked: stacked.scales.y.options.stacked, xStacked: stacked.scales.x.options.stacked, yMax: stacked.scales.y.max, yMin: stacked.scales.y.min, stepSize: stacked.scales.y.options.ticks.stepSize };
      const line = window.make('lineAxisArrays');
      out.line = { ids: Object.keys(line.scales).sort(), yMax: line.scales.y.max, yMin: line.scales.y.min, stepSize: line.scales.y.options.ticks.stepSize, type: line.scales.y.type };
      return out;
    });
    // the model's StackedBarTest builds a stacked chart with the value axis fixed to 0..20 in steps of 5
    assert.deepEqual(r.stacked.ids, ['x', 'y']);
    assert.equal(r.stacked.xStacked, true, 'xAxes[0].stacked must stack the bars');
    assert.equal(r.stacked.yStacked, true, 'yAxes[0].stacked must stack the bars');
    assert.equal(r.stacked.yMax, 20, 'yAxes[0].ticks.max must fix the top of the value axis');
    assert.equal(r.stacked.yMin, 0);
    assert.equal(r.stacked.stepSize, 5);
    assert.equal(r.line.yMax, 100);
    assert.equal(r.line.yMin, 0);
    assert.equal(r.line.stepSize, 25);
  } finally { await f.close(); }
});

test('scale ids, grid and axis title written with the Chart.js 2 property names reach the scale, and a dataset finds its scale by id', async () => {
  const f = await open('chartjs-charts');
  try {
    assertCleanLoad(f);
    await prepare(f);
    const r = await f.page.evaluate(() => {
      const chart = window.make('lineAxisIds');
      const y = chart.scales.visits;
      return { ids: Object.keys(chart.scales).sort(), axis: y.axis, max: y.max, min: y.min, gridDisplay: y.options.grid.display, title: y.options.title, datasetScale: chart.getDatasetMeta(0).yScale.id };
    });
    assert.ok(r.ids.includes('visits'), 'the axis id must become the scale id: ' + r.ids);
    assert.equal(r.axis, 'y');
    assert.deepEqual([r.min, r.max], [0, 200]);
    assert.equal(r.gridDisplay, false, 'gridLines.display=false must hide the grid');
    assert.deepEqual({ display: r.title.display, text: r.title.text }, { display: true, text: 'Visits per month' }, 'scaleLabel must become the axis title');
    assert.equal(r.datasetScale, 'visits', 'yAxisID must find the scale');
    assert.deepEqual(f.consoleErrors, []);
  } finally { await f.close(); }
});

test('the radial scale of a radar chart is applied (Chart.js 4 reads scales.r)', async () => {
  const f = await open('chartjs-charts');
  try {
    assertCleanLoad(f);
    await prepare(f);
    const r = await f.page.evaluate(() => {
      const chart = window.make('radarScale');
      return { ids: Object.keys(chart.scales), min: chart.scales.r.min, max: chart.scales.r.max };
    });
    assert.deepEqual(r.ids, ['r']);
    assert.deepEqual([r.min, r.max], [0, 10], 'ticks.min/max of the radial scale must fix its range');
  } finally { await f.close(); }
});

test('empty and malformed data: no datasets, no data, no labels, null points, strings and an emptied chart', async () => {
  const f = await open('chartjs-charts');
  try {
    assertCleanLoad(f);
    await prepare(f);
    const r = await f.page.evaluate(() => {
      const out = {};
      for (const id of ['barNoDatasets', 'barEmptyData', 'lineNoData']) {
        const chart = window.make(id);
        out[id] = { datasets: chart.data.datasets.length, painted: window.painted(id), meta: chart.data.datasets.map((d, i) => chart.getDatasetMeta(i).data.length) };
      }
      // null / undefined / NaN points and string numbers are skipped or parsed, never thrown on
      const chart = window.make('line', (c) => { c.data.datasets[0].data = [1, null, undefined, NaN, '4', 'x']; });
      out.malformed = { painted: window.painted('line'), points: chart.getDatasetMeta(0).data.length, parsed: chart.getDatasetMeta(0)._parsed.map((p) => p.y) };
      // an update to empty data empties the chart
      chart.data.datasets = []; chart.data.labels = []; chart.update();
      out.emptied = { datasets: chart.data.datasets.length };
      return out;
    });
    assert.deepEqual(r.barNoDatasets, { datasets: 0, painted: false, meta: [] }, 'a chart without datasets constructs and draws nothing, without an error');
    assert.equal(r.barEmptyData.datasets, 1);
    assert.deepEqual(r.barEmptyData.meta, [0]);
    assert.equal(r.lineNoData.datasets, 0);
    assert.equal(r.malformed.points, 6);
    assert.deepEqual(r.malformed.parsed.slice(0, 1), [1]);
    assert.equal(r.malformed.parsed[4], 4, "the string '4' is parsed as 4");
    assert.equal(r.emptied.datasets, 0);
    assert.deepEqual(f.pageErrors, []);
  } finally { await f.close(); }
});

test('updating data and options after the first render, a repeated initialisation on the same canvas and destroy', async () => {
  const f = await open('chartjs-charts');
  try {
    assertCleanLoad(f);
    await prepare(f);
    const r = await f.page.evaluate(() => {
      const out = {};
      const chart = window.make('bar');
      // update: new values, a new label, a new dataset
      const before = chart.getDatasetMeta(0).data.map((b) => Math.round(b.height));
      chart.data.datasets[0].data = [1, 1, 1];
      chart.update();
      out.shrunk = chart.getDatasetMeta(0).data.map((b) => Math.round(b.height)).every((h, i) => h < before[i] || before[i] === 0);
      chart.data.labels.push('D'); chart.data.datasets[0].data.push(2); chart.data.datasets[1].data.push(2); chart.update();
      out.bars = chart.getDatasetMeta(0).data.length;
      chart.data.datasets.push({ label: 'extra', data: [1, 2, 3, 4] }); chart.update();
      out.datasets = chart.data.datasets.length;
      // options: hiding a dataset through the legend api, and an option update
      chart.setDatasetVisibility(1, false); chart.update();
      out.hidden = !chart.isDatasetVisible(1);
      chart.options.plugins.legend = { display: false }; chart.update();
      out.legendOff = chart.legend.options.display;
      // a second Chart on a canvas that already has one fails loudly instead of drawing twice
      try { new Chart(document.getElementById('bar'), { type: 'bar', data: { labels: [], datasets: [] } }); out.second = 'accepted'; } catch (e) { out.second = e.message; }
      // destroy releases the canvas, the instance registry and later calls are harmless
      chart.destroy();
      out.afterDestroy = { registered: Chart.getChart('bar') === undefined, ctxNull: chart.ctx === null || chart.canvas === null };
      const again = window.make('bar');
      out.recreated = { registered: Chart.getChart('bar') === again, painted: window.painted('bar') };
      return out;
    });
    assert.equal(r.shrunk, true);
    assert.equal(r.bars, 4);
    assert.equal(r.datasets, 3);
    assert.equal(r.hidden, true);
    assert.equal(r.legendOff, false);
    assert.match(r.second, /Canvas is already in use/);
    assert.deepEqual(r.afterDestroy, { registered: true, ctxNull: true });
    assert.deepEqual(r.recreated, { registered: true, painted: true });
    assert.deepEqual(f.pageErrors, []);
    assert.deepEqual(f.consoleErrors, []);
  } finally { await f.close(); }
});

test('events: hover and click reach the chart, and onClick sees the clicked element', async () => {
  const f = await open('chartjs-charts');
  try {
    assertCleanLoad(f);
    await prepare(f);
    await f.page.evaluate(() => {
      window.clicks = [];
      const chart = window.make('bar', (c) => { c.options.responsive = false; c.options.onClick = (e, els) => window.clicks.push(els.map((x) => x.datasetIndex + ':' + x.index)); });
      window.__bar = chart;
    });
    const point = await f.page.evaluate(() => { const b = window.__bar.getDatasetMeta(0).data[1]; const r = document.getElementById('bar').getBoundingClientRect(); return { x: r.left + b.x, y: r.top + b.y + b.height / 2 }; });
    await f.page.mouse.click(point.x, point.y);
    await f.page.waitForFunction(() => window.clicks.length > 0, undefined, { timeout: 2000 });
    assert.deepEqual(await f.page.evaluate(() => window.clicks[0]), ['0:1']);
    await f.page.mouse.move(point.x, point.y);
    await f.page.waitForFunction(() => window.__bar.getActiveElements().length > 0, undefined, { timeout: 2000 });
    assert.equal(await f.page.evaluate(() => window.__bar.getActiveElements()[0].index), 1);
  } finally { await f.close(); }
});

test('without the chart.js script the page fails loudly and draws nothing (regression guard)', async () => {
  const f = await open('chartjs-charts', {
    extraRoutes: { '/node_modules/chart.js/dist/chart.umd.js': (req, res) => { res.writeHead(404); res.end('gone'); return true; } },
  });
  try {
    assert.ok(f.failedRequests.some((x) => x.includes('chart.umd.js')));
    await assert.rejects(f.page.evaluate(() => new Chart(document.getElementById('bar'), window.chartConfigs.bar)), /Chart is not defined/);
  } finally { await f.close(); }
});
