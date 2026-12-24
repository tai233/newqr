(function () {
  var root = document.getElementById('dash'), T = root.dataset;
  var from = document.getElementById('from'), to = document.getElementById('to');
  var COLORS = ['#5b8cff', '#38c6d9', '#9b8afb', '#4fd1a5', '#f5b861'];
  var RESPONSE = '#38c6d9', REPAIR = '#5b8cff';
  var charts = {};
  ['cDown', 'cDay', 'cDept', 'cResp', 'cHour', 'cPie', 'cShop', 'cLine', 'cFault', 'cAction', 'cResult', 'cTech'].forEach(function (id) {
    charts[id] = echarts.init(document.getElementById(id));
  });
  window.addEventListener('resize', function () {
    Object.keys(charts).forEach(function (k) { charts[k].resize(); });
  });
  var MUTED = '#8fa3bd', INK = '#e6edf7', LINE = '#1f2d45';
  function cat(data, extra) {
    return Object.assign({ type: 'category', data: data, axisTick: { show: false }, axisLine: { lineStyle: { color: LINE } },
      axisLabel: { color: MUTED, fontSize: 11 } }, extra);
  }
  function val() { return { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: LINE, type: 'dashed' } }, axisLabel: { color: MUTED, fontSize: 11 } }; }
  function legend() { return { top: 0, right: 0, type: 'scroll', itemWidth: 10, itemHeight: 10, icon: 'circle', textStyle: { color: MUTED, fontSize: 11 } }; }
  function draw(id, has, opt) {
    charts[id].setOption(Object.assign({
      color: COLORS, textStyle: { color: INK },
      tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' }, renderMode: 'richText', confine: true },
      grid: { left: 4, right: 14, top: 30, bottom: 2, containLabel: true },
      title: has ? { show: false } : { text: T.empty, left: 'center', top: 'middle', textStyle: { color: MUTED, fontSize: 13, fontWeight: 'normal' } }
    }, has ? opt : {}), true);
  }
  function stacked(id, data, names, label) {
    var keys = Object.keys(data);
    draw(id, keys.length, {
      legend: legend(), xAxis: cat(keys.map(label)), yAxis: val(),
      series: names.map(function (n, i) {
        return { name: n, type: 'bar', stack: 'a', barMaxWidth: 22, data: keys.map(function (k) { return data[k][i]; }) };
      })
    });
  }
  function hbar(id, names, values) {
    draw(id, values.some(Boolean), {
      grid: { left: 4, right: 40, top: 6, bottom: 2, containLabel: true },
      xAxis: Object.assign(val(), { show: false }), yAxis: cat(names, { inverse: true, axisLine: { show: false } }),
      series: [{ type: 'bar', barWidth: 14, label: { show: true, position: 'right', color: INK },
        data: values.map(function (v, i) { return { value: v, itemStyle: { color: COLORS[i], borderRadius: 7 } }; }) }]
    });
  }
  function down(id, data, horizontal) {
    var keys = Object.keys(data).sort(function (a, b) { return data[b][0] + data[b][1] - data[a][0] - data[a][1]; }).slice(0, horizontal ? 8 : 12);
    function series(name, i) {
      return { name: name, type: 'bar', stack: 'd', barMaxWidth: horizontal ? 14 : 26, data: keys.map(function (k) { return data[k][i]; }) };
    }
    var names = cat(keys.map(function (k) { return horizontal ? k : k.replace(' - ', '\n'); }), horizontal ? { inverse: true } : {});
    if (!horizontal) names.axisLabel.interval = 0;
    draw(id, keys.length, {
      color: [RESPONSE, REPAIR], legend: legend(),
      xAxis: horizontal ? val() : names, yAxis: horizontal ? names : val(),
      series: [series(T.response, 0), series(T.repair, 1)]
    });
  }
  function donut(id, items, colors) {
    var total = items.reduce(function (x, y) { return x + y.value; }, 0);
    draw(id, total, {
      color: colors, tooltip: { trigger: 'item', renderMode: 'richText', confine: true },
      legend: Object.assign(legend(), { top: 'auto', right: 'auto', bottom: 0, left: 'center' }),
      title: { text: String(Math.round(total * 10) / 10), left: 'center', top: '35%', textStyle: { color: INK, fontSize: 20 } },
      series: [{ type: 'pie', radius: ['52%', '72%'], center: ['50%', '42%'], label: { show: false },
        itemStyle: { borderColor: '#111b2d', borderWidth: 2 }, data: items }]
    });
  }
  function text(id, v) { document.getElementById(id).textContent = v; }
  function extra(id, data, bar) {
    var keys = Object.keys(data).sort(function (a, b) { return data[b] - data[a]; }).slice(0, 8);
    if (!bar || !keys.length) return donut(id, keys.map(function (k) { return { name: k, value: data[k] }; }), COLORS);
    draw(id, true, {
      color: COLORS, grid: { left: 4, right: 36, top: 6, bottom: 2, containLabel: true },
      xAxis: Object.assign(val(), { show: false }), yAxis: cat(keys, { inverse: true, axisLine: { show: false } }),
      series: [{ type: 'bar', barWidth: 14, label: { show: true, position: 'right', color: INK },
        itemStyle: { borderRadius: 7 }, data: keys.map(function (k) { return data[k]; }) }]
    });
  }
  function iso(d) { return d.getUTCFullYear() + '-' + String(d.getUTCMonth() + 1).padStart(2, '0') + '-' + String(d.getUTCDate()).padStart(2, '0'); }
  function mark(range) {
    document.querySelectorAll('[data-range]').forEach(function (x) { x.classList.toggle('on', x.dataset.range === range); });
  }
  function pick(range) {
    var d = new Date(T.today + 'T00:00:00Z');
    if (range === 'week') d.setUTCDate(d.getUTCDate() - (d.getUTCDay() + 6) % 7);
    if (range === 'month') d.setUTCDate(1);
    from.value = iso(d);
    to.value = T.today;
    mark(range);
    load();
  }
  document.querySelectorAll('[data-range]').forEach(function (b) {
    b.addEventListener('click', function () { pick(b.dataset.range); });
  });
  function show(d) {
    text('kDown', Math.round((d.responseMin + d.repairMin) * 10) / 10);
    down('cDown', d.downDevice, true); down('cLine', d.downLine, false);
    donut('cShop', Object.keys(d.downShop).map(function (k) {
      return { name: k, value: Math.round((d.downShop[k][0] + d.downShop[k][1]) * 10) / 10 };
    }), COLORS);
    extra('cFault', d.fault || {}); extra('cAction', d.action || {}); extra('cResult', d.result || {});
    extra('cTech', d.tech || {}, true);
    setTimeout(function () { Object.keys(charts).forEach(function (k) { charts[k].resize(); }); }, 0);
    if (!from.value) from.value = d.from;
    if (!to.value) to.value = d.to;
    var err = document.getElementById('err');
    err.hidden = !d.error; err.textContent = T.error;
    var top = d.deptCalls.indexOf(Math.max.apply(null, d.deptCalls));
    var peak = Object.keys(d.hours).sort(function (a, b) { return sum(d.hours[b]) - sum(d.hours[a]); })[0];
    text('kCalls', d.calls); text('kRepair', d.repairMin);
    text('kTop', d.calls ? d.names[top] : '-'); text('kPeak', peak ? peak + 'h' : '-');
    stacked('cDay', d.days, d.names, function (k) { return k.slice(8) + '/' + k.slice(5, 7); });
    stacked('cHour', d.hours, d.names, function (k) { return k + 'h'; });
    hbar('cDept', d.names, d.deptCalls);
    hbar('cResp', d.names, d.deptResponse);
    donut('cPie', [{ name: T.response, value: d.responseMin }, { name: T.repair, value: d.repairMin }], [RESPONSE, REPAIR]);
  }
  function sum(a) { return a.reduce(function (x, y) { return x + y; }, 0); }
  function load() {
    var q = new URLSearchParams();
    if (from.value) q.set('from', from.value);
    if (to.value) q.set('to', to.value);
    fetch(T.url + '?' + q, { headers: { Accept: 'application/json' } })
      .then(function (r) { if (!r.ok || r.redirected) throw new Error(); return r.json(); })
      .then(show)
      .catch(function () { var e = document.getElementById('err'); e.hidden = false; e.textContent = T.error; });
  }
  function custom() { mark(''); load(); }
  from.addEventListener('change', custom);
  to.addEventListener('change', custom);
  pick('week');
  setInterval(load, 60000);
})();
