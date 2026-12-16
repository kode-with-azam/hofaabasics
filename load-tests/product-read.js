// Phase 5 baseline: random reads of the five demo products, straight at storefront-service.
// Run: k6 run load-tests/product-read.js     (BASE=http://localhost:8091 by default)
import http from 'k6/http';
import { check } from 'k6';

export const options = {
  vus: 20,                 // 20 virtual users, each looping as fast as it can
  duration: '20s',
  thresholds: { http_req_failed: ['rate<0.01'] },   // fail the run if more than 1% of requests fail
};

const BASE = __ENV.BASE || 'http://localhost:8091';
const SKUS = ['LAP-001', 'LAP-002', 'MOU-001', 'KEY-001', 'MON-001'];

export default function () {
  const sku = SKUS[Math.floor(Math.random() * SKUS.length)];
  const res = http.get(`${BASE}/api/products/${sku}`);
  check(res, { 'status is 200': (r) => r.status === 200 });
}