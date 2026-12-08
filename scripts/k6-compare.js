// 解析两份 k6 --summary-export 的 JSON，输出「缓存 ON vs OFF」对比表
//
// 用法：
//   node scripts/k6-compare.js scripts/k6-on.json scripts/k6-off.json
// 若省略参数，默认读仓库内的 scripts/k6-on.json 与 scripts/k6-off.json
//
// 注意：k6 默认 summary-export 只输出 p(90)/p(95)（不带 p(99)）。
//   若要看 p99，需在脚本里加阈值，例如 options.thresholds 增加
//   'http_req_duration': ['p(99)<1000']，k6 才会把 p(99) 写进 values。

const fs = require('fs');

function load(p) {
  try {
    return JSON.parse(fs.readFileSync(p, 'utf8'));
  } catch (e) {
    console.error(`无法读取或解析 ${p}: ${e.message}`);
    process.exit(1);
  }
}

const onPath = process.argv[2] || 'scripts/k6-on.json';
const offPath = process.argv[3] || 'scripts/k6-off.json';
const on = load(onPath);
const off = load(offPath);

function vals(d, name) {
  return (d.metrics && d.metrics[name] && d.metrics[name].values) || {};
}

// k6 默认只导出 p(90)/p(95)；这里优先取带括号的 "p(95)" 键
function dur(v, key) {
  if (v == null) return undefined;
  if (v['p(' + key + ')'] != null) return v['p(' + key + ')'];
  if (v[key] != null) return v[key];
  return undefined;
}

const onDur = vals(on, 'http_req_duration');
const offDur = vals(off, 'http_req_duration');
const onFail = vals(on, 'http_req_failed');
const offFail = vals(off, 'http_req_failed');
const onReq = vals(on, 'http_reqs');
const offReq = vals(off, 'http_reqs');

function pct(improved, base) {
  if (base === 0 || base == null) return 'n/a';
  return (((base - improved) / base) * 100).toFixed(1) + '%';
}

console.log('============================================================');
console.log('  商品读链路缓存收益量化：缓存 ON  vs  OFF（DB 直读）');
console.log('============================================================');
console.log('');
console.log('指标'.padEnd(22) + 'ON (缓存)'.padStart(16) + 'OFF (直读)'.padStart(16) + '  改善'.padStart(12));
console.log('-'.repeat(66));

const rows = [
  ['P95 延迟 (ms)', dur(onDur, '95'), dur(offDur, '95'), 'ms', true],
  ['平均延迟 (ms)', onDur.avg, offDur.avg, 'ms', true],
  ['中位数 (ms)', onDur.med, offDur.med, 'ms', true],
  ['最大延迟 (ms)', onDur.max, offDur.max, 'ms', true],
  ['吞吐 (req/s)', onReq.rate, offReq.rate, '', false],
  ['请求总数', onReq.count, offReq.count, '', false],
  ['失败率', onFail.rate, offFail.rate, '', false],
];

for (const [label, onV, offV, unit, lowerBetter] of rows) {
  const onS = onV == null ? 'n/a' : (unit === 'ms' ? onV.toFixed(2) : String(onV));
  const offS = offV == null ? 'n/a' : (unit === 'ms' ? offV.toFixed(2) : String(offV));
  let imp = 'n/a';
  if (onV != null && offV != null && offV !== 0) {
    if (label === '失败率') {
      imp = pct(onV, offV) + ' (相对)';
    } else if (label === '吞吐 (req/s)') {
      imp = (((onV - offV) / offV) * 100).toFixed(1) + '% ↑';
    } else if (lowerBetter) {
      imp = pct(onV, offV) + ' ↓';
    } else {
      imp = pct(offV, onV) + ' ↑';
    }
  }
  console.log(label.padEnd(22) + onS.padStart(16) + offS.padStart(16) + ('  ' + imp).padStart(12));
}

console.log('-'.repeat(66));
console.log('说明：延迟类指标 ↓ 表示更低（更好）；吞吐 ↑ 表示更高（更好）。');
console.log('      固定 key 集合稳态下缓存命中率接近 100%，体现 cache-aside 对 DB 的卸载。');
console.log('      p99 需为 k6 加阈值后才会导出；本表以 p95 作为尾部延迟代表。');
