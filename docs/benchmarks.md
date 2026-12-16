# Benchmarks

| Date | Test | Requests | Req/s | p95 | Mongo queries | Note |
|---|---|---|---|---|---|---|
| 2026-12-15 | product-read (20 VUs, 20 s, port 8091) | … | … | … ms | … | before cache (Phase 5) |

Run	Requests	Req/s	p95	Mongo queries
1st (cold)	13,895	694	72.3 ms	n/a
2nd (warm)	27,588	1,379	29.7 ms	27,590
| 2026-12-15 | product-read (20 VUs, 20 s, port 8091) | 45,993 | 2,300 | 16.2 ms | 1 | after cache aside (Phase 5) |