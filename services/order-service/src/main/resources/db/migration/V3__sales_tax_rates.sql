-- Reference data: identical in every environment, production included.
-- A rate change is a NEW migration that sets valid_to on the old row and inserts the new one; never UPDATE a rate.
CREATE EXTENSION IF NOT EXISTS btree_gist;   -- same as Step 2.8: lets the exclusion constraint compare province and tax with =

CREATE TABLE orders.sales_tax_rate (
  province    CHAR(2)      NOT NULL,
  tax         VARCHAR(3)   NOT NULL,          -- GST, HST, PST, QST, RST
  rate        NUMERIC(6,5) NOT NULL,          -- a fraction: 0.13000 = 13 %, 0.09975 = 9.975 %
  valid_from  DATE         NOT NULL,          -- included
  valid_to    DATE,                           -- excluded; NULL = still in force
  source      VARCHAR(200) NOT NULL,          -- where the number came from
  CONSTRAINT pk_sales_tax_rate PRIMARY KEY (province, tax, valid_from),
  CONSTRAINT ck_sales_tax_rate_province CHECK (province IN ('AB','BC','MB','NB','NL','NS','NT','NU','ON','PE','QC','SK','YT')),
  CONSTRAINT ck_sales_tax_rate_tax      CHECK (tax IN ('GST','HST','PST','QST','RST')),
  CONSTRAINT ck_sales_tax_rate_rate     CHECK (rate >= 0 AND rate < 1),
  CONSTRAINT ck_sales_tax_rate_period   CHECK (valid_to IS NULL OR valid_to > valid_from),
  -- one rate per tax per province at any date; daterange(x, NULL) runs forever
  CONSTRAINT ex_sales_tax_rate_no_overlap EXCLUDE USING gist (
    province WITH =, tax WITH =, daterange(valid_from, valid_to) WITH &&)
);

-- Current rows start at the last rate change in Canada (1 April 2025).
-- Add older rows only if you ever need to re-price orders from before that date.
INSERT INTO orders.sales_tax_rate (province, tax, rate, valid_from, valid_to, source) VALUES
  -- federal GST where there is no HST
  ('AB','GST',0.05000,'2025-04-01',NULL,'CRA GST/HST rates'),
  ('BC','GST',0.05000,'2025-04-01',NULL,'CRA GST/HST rates'),
  ('MB','GST',0.05000,'2025-04-01',NULL,'CRA GST/HST rates'),
  ('NT','GST',0.05000,'2025-04-01',NULL,'CRA GST/HST rates'),
  ('NU','GST',0.05000,'2025-04-01',NULL,'CRA GST/HST rates'),
  ('QC','GST',0.05000,'2025-04-01',NULL,'CRA GST/HST rates'),
  ('SK','GST',0.05000,'2025-04-01',NULL,'CRA GST/HST rates'),
  ('YT','GST',0.05000,'2025-04-01',NULL,'CRA GST/HST rates'),
  -- harmonized sales tax (federal + provincial in one rate)
  ('NB','HST',0.15000,'2025-04-01',NULL,'CRA GST/HST rates'),
  ('NL','HST',0.15000,'2025-04-01',NULL,'CRA GST/HST rates'),
  ('NS','HST',0.15000,'2010-07-01','2025-04-01','CRA GST/HST rates'),   -- the old rate, kept for old orders
  ('NS','HST',0.14000,'2025-04-01',NULL,'CRA GST/HST rates'),
  ('ON','HST',0.13000,'2025-04-01',NULL,'CRA GST/HST rates'),
  ('PE','HST',0.15000,'2025-04-01',NULL,'CRA GST/HST rates'),
  -- separate provincial taxes, charged on top of GST
  ('BC','PST',0.07000,'2025-04-01',NULL,'BC Ministry of Finance'),
  ('SK','PST',0.06000,'2025-04-01',NULL,'Saskatchewan Ministry of Finance'),
  ('MB','RST',0.07000,'2025-04-01',NULL,'Manitoba Finance'),
  ('QC','QST',0.09975,'2025-04-01',NULL,'Revenu Québec');