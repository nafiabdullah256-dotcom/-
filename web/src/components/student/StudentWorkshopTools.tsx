import { useMemo, useState } from 'react';
import { Plus, Trash2 } from 'lucide-react';
import { STUDENT_ACCOUNTS_BY_CODE, getSampleInventoryEvents } from '../../data/student/studentAccountsCatalog';
import {
  formatTaka,
  localizeNumber,
  normalizeDigits,
  parseNonNegativeAmountToPaisa,
} from '../../domain/currency';
import {
  buildFinancialStatements,
  calculateAssetDisposal,
  calculateCapitalEquity,
  calculateInventoryValuation,
  calculateLoanSchedule,
  calculateStraightLineDepreciation,
  calculateWrittenDownValueDepreciation,
} from '../../domain/studentAccountingEngine';
import type { AppLanguage } from '../../i18n/strings';
import type { StudentStrings } from '../../i18n/studentStrings';
import {
  DEPRECIATION_METHOD_LABELS,
  INVENTORY_METHOD_LABELS,
  getLocalizedText,
  type InventoryEventType,
  type StudentDepreciationMethod,
  type StudentInventoryEvent,
  type StudentInventoryMethod,
} from '../../types/student';

interface WorkshopToolProps {
  language: AppLanguage;
  sStrings: StudentStrings;
}

function parseTakaSafe(raw: string): number {
  return parseNonNegativeAmountToPaisa(raw, true) ?? 0;
}

function parseDoubleSafe(raw: string, fallback = 0): number {
  const cleaned = normalizeDigits(raw).replace(/,/g, '').trim();
  if (!cleaned) return fallback;
  const val = Number(cleaned);
  return Number.isFinite(val) ? val : fallback;
}

function parseIntSafe(raw: string, fallback = 1): number {
  const cleaned = normalizeDigits(raw).replace(/[^\d]/g, '');
  if (!cleaned) return fallback;
  const val = Number.parseInt(cleaned, 10);
  return Number.isFinite(val) && val > 0 ? val : fallback;
}

function formatRatio(val: number | null, suffix = 'x'): string {
  if (val === null || !Number.isFinite(val)) return '—';
  return `${val.toFixed(2)}${suffix}`;
}

export function AssetsAndDepreciationTool({ language, sStrings }: WorkshopToolProps) {
  const [method, setMethod] = useState<StudentDepreciationMethod>('STRAIGHT_LINE');
  const [cost, setCost] = useState('110000');
  const [salvage, setSalvage] = useState('10000');
  const [life, setLife] = useState('5');
  const [wdvRate, setWdvRate] = useState('20');

  const [dispCost, setDispCost] = useState('100000');
  const [dispAccDep, setDispAccDep] = useState('60000');
  const [dispProceeds, setDispProceeds] = useState('45000');

  const depResult = useMemo(() => {
    const costPaisa = parseTakaSafe(cost);
    const salvagePaisa = parseTakaSafe(salvage);
    const years = Math.min(30, parseIntSafe(life, 1));
    if (method === 'STRAIGHT_LINE') {
      return calculateStraightLineDepreciation(costPaisa, salvagePaisa, years);
    }
    const rate = parseDoubleSafe(wdvRate, 20);
    return calculateWrittenDownValueDepreciation(costPaisa, rate, years, salvagePaisa);
  }, [method, cost, salvage, life, wdvRate]);

  const disposal = useMemo(
    () =>
      calculateAssetDisposal(
        parseTakaSafe(dispCost),
        parseTakaSafe(dispAccDep),
        parseTakaSafe(dispProceeds)
      ),
    [dispCost, dispAccDep, dispProceeds]
  );

  return (
    <div className="student-stack">
      <section className="card compact-card">
        <h3 className="card-heading">{sStrings.depreciationScheduleTitle}</h3>
        <div className="filter-chip-row">
          {(['STRAIGHT_LINE', 'WRITTEN_DOWN_VALUE'] as const).map((m) => (
            <button
              key={m}
              type="button"
              className={`chip-btn ${method === m ? 'active' : ''}`}
              onClick={() => setMethod(m)}
              data-testid={`dep_method_${m.toLowerCase()}`}
            >
              {getLocalizedText(DEPRECIATION_METHOD_LABELS[m], language)}
            </button>
          ))}
        </div>

        <div className="student-field-grid">
          <label className="form-field">
            <span className="form-label">{sStrings.assetCostLabel}</span>
            <input className="text-input" value={cost} onChange={(e) => setCost(e.target.value)} inputMode="decimal" />
          </label>
          <label className="form-field">
            <span className="form-label">{sStrings.salvageValueLabel}</span>
            <input className="text-input" value={salvage} onChange={(e) => setSalvage(e.target.value)} inputMode="decimal" />
          </label>
          <label className="form-field">
            <span className="form-label">{sStrings.usefulLifeYearsLabel}</span>
            <input className="text-input" value={life} onChange={(e) => setLife(e.target.value)} inputMode="numeric" />
          </label>
          {method === 'WRITTEN_DOWN_VALUE' && (
            <label className="form-field">
              <span className="form-label">{sStrings.wdvRateLabel}</span>
              <input className="text-input" value={wdvRate} onChange={(e) => setWdvRate(e.target.value)} inputMode="decimal" />
            </label>
          )}
        </div>

        <div className="student-summary-line">
          <span>{sStrings.totalDepLabel}</span>
          <strong>{formatTaka(depResult.totalDepreciationPaisa, language)}</strong>
        </div>

        {depResult.schedule.length > 0 && (
          <div className="student-table-wrap">
            <table className="student-table">
              <thead>
                <tr>
                  <th>{sStrings.yearLabel}</th>
                  <th>{sStrings.openingBvLabel}</th>
                  <th>{sStrings.depAmountLabel}</th>
                  <th>{sStrings.accDepLabel}</th>
                  <th>{sStrings.closingBvLabel}</th>
                </tr>
              </thead>
              <tbody>
                {depResult.schedule.map((row) => (
                  <tr key={row.year}>
                    <td>{localizeNumber(row.year, language)}</td>
                    <td>{formatTaka(row.openingBookValuePaisa, language)}</td>
                    <td>{formatTaka(row.depreciationPaisa, language)}</td>
                    <td>{formatTaka(row.accumulatedDepreciationPaisa, language)}</td>
                    <td>{formatTaka(row.closingBookValuePaisa, language)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      <section className="card compact-card">
        <h3 className="card-heading">{sStrings.assetDisposalTitle}</h3>
        <div className="student-field-grid">
          <label className="form-field">
            <span className="form-label">{sStrings.assetCostLabel}</span>
            <input className="text-input" value={dispCost} onChange={(e) => setDispCost(e.target.value)} inputMode="decimal" />
          </label>
          <label className="form-field">
            <span className="form-label">{sStrings.accDepInputLabel}</span>
            <input className="text-input" value={dispAccDep} onChange={(e) => setDispAccDep(e.target.value)} inputMode="decimal" />
          </label>
          <label className="form-field">
            <span className="form-label">{sStrings.saleProceedsLabel}</span>
            <input className="text-input" value={dispProceeds} onChange={(e) => setDispProceeds(e.target.value)} inputMode="decimal" />
          </label>
        </div>

        <div className="student-kv-list">
          <div className="student-kv-row">
            <span>{sStrings.netBookValueLabel}</span>
            <strong>{formatTaka(disposal.netBookValuePaisa, language)}</strong>
          </div>
          <div className="student-kv-row">
            <span>
              {disposal.gainOrLossPaisa > 0
                ? sStrings.gainOnDisposalLabel
                : disposal.gainOrLossPaisa < 0
                ? sStrings.lossOnDisposalLabel
                : sStrings.breakEvenLabel}
            </span>
            <strong className={disposal.gainOrLossPaisa > 0 ? 'amt-in' : disposal.gainOrLossPaisa < 0 ? 'amt-out' : ''}>
              {formatTaka(Math.abs(disposal.gainOrLossPaisa), language)}
            </strong>
          </div>
        </div>

        {disposal.journalLines.length > 0 && (
          <div className="student-journal-preview">
            {disposal.journalLines.map((line, i) => {
              const acct = STUDENT_ACCOUNTS_BY_CODE[line.accountCode];
              const isDr = line.debitPaisa > 0;
              return (
                <div key={`${line.accountCode}-${i}`} className="student-kv-row">
                  <span>
                    {isDr ? (language === 'bn' ? 'ডে.' : 'Dr.') : (language === 'bn' ? 'ক্রে.' : 'Cr.')}{' '}
                    {acct ? getLocalizedText(acct.name, language) : line.accountCode}
                  </span>
                  <strong>{formatTaka(isDr ? line.debitPaisa : line.creditPaisa, language)}</strong>
                </div>
              );
            })}
          </div>
        )}
      </section>
    </div>
  );
}

export function LoansAndCapitalTool({ language, sStrings }: WorkshopToolProps) {
  const [principal, setPrincipal] = useState('200000');
  const [rate, setRate] = useState('12');
  const [years, setYears] = useState('3');

  const [openCap, setOpenCap] = useState('200000');
  const [addCap, setAddCap] = useState('40000');
  const [rev, setRev] = useState('120000');
  const [exp, setExp] = useState('60000');
  const [drawings, setDrawings] = useState('25000');
  const [endAssets, setEndAssets] = useState('');
  const [endLiab, setEndLiab] = useState('');

  const loanResult = useMemo(
    () =>
      calculateLoanSchedule(
        parseTakaSafe(principal),
        parseDoubleSafe(rate, 0),
        Math.min(30, parseIntSafe(years, 1))
      ),
    [principal, rate, years]
  );

  const equityResult = useMemo(() => {
    const assetsVal = endAssets.trim() ? parseTakaSafe(endAssets) : null;
    const liabVal = endLiab.trim() ? parseTakaSafe(endLiab) : null;
    return calculateCapitalEquity(
      parseTakaSafe(openCap),
      parseTakaSafe(addCap),
      parseTakaSafe(rev),
      parseTakaSafe(exp),
      parseTakaSafe(drawings),
      assetsVal,
      liabVal
    );
  }, [openCap, addCap, rev, exp, drawings, endAssets, endLiab]);

  return (
    <div className="student-stack">
      <section className="card compact-card">
        <h3 className="card-heading">{sStrings.loanCalcTitle}</h3>
        <div className="student-field-grid">
          <label className="form-field">
            <span className="form-label">{sStrings.principalLabel}</span>
            <input className="text-input" value={principal} onChange={(e) => setPrincipal(e.target.value)} inputMode="decimal" />
          </label>
          <label className="form-field">
            <span className="form-label">{sStrings.interestRateLabel}</span>
            <input className="text-input" value={rate} onChange={(e) => setRate(e.target.value)} inputMode="decimal" />
          </label>
          <label className="form-field">
            <span className="form-label">{sStrings.periodsYearsLabel}</span>
            <input className="text-input" value={years} onChange={(e) => setYears(e.target.value)} inputMode="numeric" />
          </label>
        </div>

        <div className="student-kv-list">
          <div className="student-kv-row">
            <span>{sStrings.simpleInterestLabel}</span>
            <strong>{formatTaka(loanResult.simpleTotalInterestPaisa, language)}</strong>
          </div>
          <div className="student-kv-row">
            <span>{sStrings.periodicPaymentLabel}</span>
            <strong>{formatTaka(loanResult.periodicPaymentPaisa, language)}</strong>
          </div>
          <div className="student-kv-row">
            <span>{sStrings.totalInterestLabel}</span>
            <strong>{formatTaka(loanResult.totalInterestPaisa, language)}</strong>
          </div>
          <div className="student-kv-row">
            <span>{sStrings.totalPayableLabel}</span>
            <strong>{formatTaka(loanResult.totalPayablePaisa, language)}</strong>
          </div>
        </div>

        {loanResult.schedule.length > 0 && (
          <div className="student-table-wrap">
            <table className="student-table">
              <thead>
                <tr>
                  <th>{sStrings.yearLabel}</th>
                  <th>{language === 'bn' ? 'কিস্তি' : 'Payment'}</th>
                  <th>{language === 'bn' ? 'সুদ' : 'Interest'}</th>
                  <th>{language === 'bn' ? 'আসল' : 'Principal'}</th>
                  <th>{language === 'bn' ? 'অবশিষ্ট' : 'Closing'}</th>
                </tr>
              </thead>
              <tbody>
                {loanResult.schedule.map((row) => (
                  <tr key={row.period}>
                    <td>{localizeNumber(row.period, language)}</td>
                    <td>{formatTaka(row.paymentPaisa, language)}</td>
                    <td>{formatTaka(row.interestPaisa, language)}</td>
                    <td>{formatTaka(row.principalRepaidPaisa, language)}</td>
                    <td>{formatTaka(row.closingPrincipalPaisa, language)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      <section className="card compact-card">
        <h3 className="card-heading">{sStrings.capitalEquityTitle}</h3>
        <div className="student-field-grid">
          <label className="form-field">
            <span className="form-label">{sStrings.openingCapitalLabel}</span>
            <input className="text-input" value={openCap} onChange={(e) => setOpenCap(e.target.value)} inputMode="decimal" />
          </label>
          <label className="form-field">
            <span className="form-label">{sStrings.additionalCapitalLabel}</span>
            <input className="text-input" value={addCap} onChange={(e) => setAddCap(e.target.value)} inputMode="decimal" />
          </label>
          <label className="form-field">
            <span className="form-label">{sStrings.revenueLabel}</span>
            <input className="text-input" value={rev} onChange={(e) => setRev(e.target.value)} inputMode="decimal" />
          </label>
          <label className="form-field">
            <span className="form-label">{sStrings.expensesLabel}</span>
            <input className="text-input" value={exp} onChange={(e) => setExp(e.target.value)} inputMode="decimal" />
          </label>
          <label className="form-field">
            <span className="form-label">{sStrings.drawingsLabel}</span>
            <input className="text-input" value={drawings} onChange={(e) => setDrawings(e.target.value)} inputMode="decimal" />
          </label>
          <label className="form-field">
            <span className="form-label">{sStrings.endingAssetsOptionalLabel}</span>
            <input className="text-input" value={endAssets} onChange={(e) => setEndAssets(e.target.value)} inputMode="decimal" />
          </label>
          <label className="form-field">
            <span className="form-label">{sStrings.endingLiabilitiesOptionalLabel}</span>
            <input className="text-input" value={endLiab} onChange={(e) => setEndLiab(e.target.value)} inputMode="decimal" />
          </label>
        </div>

        <div className="student-kv-list">
          <div className="student-kv-row">
            <span>{equityResult.netProfitOrLossPaisa >= 0 ? sStrings.netProfitLabel : sStrings.netLossLabel}</span>
            <strong className={equityResult.netProfitOrLossPaisa >= 0 ? 'amt-in' : 'amt-out'}>
              {formatTaka(equityResult.netProfitOrLossPaisa, language)}
            </strong>
          </div>
          <div className="student-kv-row highlight">
            <span>{sStrings.endingEquityLabel}</span>
            <strong>{formatTaka(equityResult.endingEquityPaisa, language)}</strong>
          </div>
          {equityResult.accountingEquationAssetsCheckPaisa !== null && (
            <div className={`student-banner ${equityResult.isEquationBalanced ? 'ok' : 'warn'}`}>
              <span>
                {equityResult.isEquationBalanced
                  ? sStrings.equationBalancedLabel
                  : sStrings.equationUnbalancedLabel}
              </span>
              <strong>A − L = {formatTaka(equityResult.accountingEquationAssetsCheckPaisa, language)}</strong>
            </div>
          )}
        </div>
      </section>
    </div>
  );
}

export function FinancialStatementsTool({ language, sStrings }: WorkshopToolProps) {
  const [sales, setSales] = useState('300000');
  const [salesRet, setSalesRet] = useState('0');
  const [openInv, setOpenInv] = useState('40000');
  const [purchases, setPurchases] = useState('180000');
  const [purRet, setPurRet] = useState('0');
  const [directExp, setDirectExp] = useState('0');
  const [closeInv, setCloseInv] = useState('30000');
  const [otherInc, setOtherInc] = useState('5000');
  const [opExp, setOpExp] = useState('55000');
  const [depExp, setDepExp] = useState('10000');
  const [intExp, setIntExp] = useState('0');
  const [nonCurrentGross, setNonCurrentGross] = useState('250000');
  const [accDep, setAccDep] = useState('50000');
  const [cashBank, setCashBank] = useState('120000');
  const [receivables, setReceivables] = useState('40000');
  const [prepaid, setPrepaid] = useState('0');
  const [payables, setPayables] = useState('60000');
  const [stLoan, setStLoan] = useState('0');
  const [ltLoan, setLtLoan] = useState('50000');
  const [openCap, setOpenCap] = useState('250000');
  const [addCap, setAddCap] = useState('0');
  const [drawings, setDrawings] = useState('20000');

  const result = useMemo(
    () =>
      buildFinancialStatements({
        salesPaisa: parseTakaSafe(sales),
        salesReturnsPaisa: parseTakaSafe(salesRet),
        openingInventoryPaisa: parseTakaSafe(openInv),
        purchasesPaisa: parseTakaSafe(purchases),
        purchaseReturnsPaisa: parseTakaSafe(purRet),
        directExpensesPaisa: parseTakaSafe(directExp),
        closingInventoryPaisa: parseTakaSafe(closeInv),
        otherIncomePaisa: parseTakaSafe(otherInc),
        operatingExpensesPaisa: parseTakaSafe(opExp),
        depreciationExpensePaisa: parseTakaSafe(depExp),
        interestExpensePaisa: parseTakaSafe(intExp),
        nonCurrentAssetsGrossPaisa: parseTakaSafe(nonCurrentGross),
        accumulatedDepreciationPaisa: parseTakaSafe(accDep),
        cashAndBankPaisa: parseTakaSafe(cashBank),
        receivablesPaisa: parseTakaSafe(receivables),
        prepaidExpensesPaisa: parseTakaSafe(prepaid),
        payablesPaisa: parseTakaSafe(payables),
        shortTermLoansPaisa: parseTakaSafe(stLoan),
        longTermLoansPaisa: parseTakaSafe(ltLoan),
        openingCapitalPaisa: parseTakaSafe(openCap),
        additionalCapitalPaisa: parseTakaSafe(addCap),
        drawingsPaisa: parseTakaSafe(drawings),
      }),
    [
      sales, salesRet, openInv, purchases, purRet, directExp, closeInv,
      otherInc, opExp, depExp, intExp, nonCurrentGross, accDep, cashBank,
      receivables, prepaid, payables, stLoan, ltLoan, openCap, addCap, drawings,
    ]
  );

  const fields: Array<[string, string, (v: string) => void]> = [
    [language === 'bn' ? 'বিক্রয় (৳)' : 'Sales (৳)', sales, setSales],
    [language === 'bn' ? 'বিক্রয় ফেরত (৳)' : 'Sales Returns (৳)', salesRet, setSalesRet],
    [language === 'bn' ? 'প্রারম্ভিক মজুদ (৳)' : 'Opening Stock (৳)', openInv, setOpenInv],
    [language === 'bn' ? 'ক্রয় (৳)' : 'Purchases (৳)', purchases, setPurchases],
    [language === 'bn' ? 'ক্রয় ফেরত (৳)' : 'Purchase Returns (৳)', purRet, setPurRet],
    [language === 'bn' ? 'প্রত্যক্ষ খরচ (৳)' : 'Direct Expenses (৳)', directExp, setDirectExp],
    [language === 'bn' ? 'সমাপনী মজুদ (৳)' : 'Closing Stock (৳)', closeInv, setCloseInv],
    [language === 'bn' ? 'অন্যান্য আয় (৳)' : 'Other Income (৳)', otherInc, setOtherInc],
    [language === 'bn' ? 'পরিচালন ব্যয় (৳)' : 'Operating Exp. (৳)', opExp, setOpExp],
    [language === 'bn' ? 'অবচয় খরচ (৳)' : 'Depreciation Exp. (৳)', depExp, setDepExp],
    [language === 'bn' ? 'সুদ খরচ (৳)' : 'Interest Exp. (৳)', intExp, setIntExp],
    [language === 'bn' ? 'স্থায়ী সম্পদ মোট (৳)' : 'Fixed Assets Gross (৳)', nonCurrentGross, setNonCurrentGross],
    [language === 'bn' ? 'পুঞ্জীভূত অবচয় (৳)' : 'Acc. Depreciation (৳)', accDep, setAccDep],
    [language === 'bn' ? 'নগদ ও ব্যাংক (৳)' : 'Cash & Bank (৳)', cashBank, setCashBank],
    [language === 'bn' ? 'প্রাপ্য হিসাব (৳)' : 'Receivables (৳)', receivables, setReceivables],
    [language === 'bn' ? 'অগ্রিম খরচ (৳)' : 'Prepaid Exp. (৳)', prepaid, setPrepaid],
    [language === 'bn' ? 'প্রদেয় হিসাব (৳)' : 'Payables (৳)', payables, setPayables],
    [language === 'bn' ? 'স্বল্পমেয়াদি ঋণ (৳)' : 'Short-term Loan (৳)', stLoan, setStLoan],
    [language === 'bn' ? 'দীর্ঘমেয়াদি ঋণ (৳)' : 'Long-term Loan (৳)', ltLoan, setLtLoan],
    [sStrings.openingCapitalLabel, openCap, setOpenCap],
    [sStrings.additionalCapitalLabel, addCap, setAddCap],
    [sStrings.drawingsLabel, drawings, setDrawings],
  ];

  return (
    <div className="student-stack">
      <section className="card compact-card">
        <h3 className="card-heading">{sStrings.statementsTitle}</h3>
        <div className="student-field-grid">
          {fields.map(([lbl, val, setter]) => (
            <label key={lbl} className="form-field">
              <span className="form-label">{lbl}</span>
              <input className="text-input" value={val} onChange={(e) => setter(e.target.value)} inputMode="decimal" />
            </label>
          ))}
        </div>
      </section>

      <section className="card compact-card">
        <h3 className="card-heading">{language === 'bn' ? 'আয় বিবরণী ও উদ্বৃত্তপত্র' : 'Income Statement & Balance Sheet'}</h3>
        <div className="student-kv-list">
          <div className="student-kv-row"><span>{language === 'bn' ? 'নিট বিক্রয়' : 'Net Sales'}</span><strong>{formatTaka(result.netSalesPaisa, language)}</strong></div>
          <div className="student-kv-row"><span>{sStrings.cogsLabel}</span><strong>{formatTaka(result.costOfGoodsSoldPaisa, language)}</strong></div>
          <div className="student-kv-row highlight"><span>{sStrings.grossProfitLabel}</span><strong>{formatTaka(result.grossProfitPaisa, language)}</strong></div>
          <div className="student-kv-row highlight"><span>{result.netProfitPaisa >= 0 ? sStrings.netProfitLabel : sStrings.netLossLabel}</span><strong className={result.netProfitPaisa >= 0 ? 'amt-in' : 'amt-out'}>{formatTaka(result.netProfitPaisa, language)}</strong></div>
          <div className="student-kv-row"><span>{language === 'bn' ? 'মোট সম্পদ' : 'Total Assets'}</span><strong>{formatTaka(result.totalAssetsPaisa, language)}</strong></div>
          <div className="student-kv-row"><span>{language === 'bn' ? 'মোট দায়' : 'Total Liabilities'}</span><strong>{formatTaka(result.totalLiabilitiesPaisa, language)}</strong></div>
          <div className="student-kv-row"><span>{sStrings.endingEquityLabel}</span><strong>{formatTaka(result.endingEquityPaisa, language)}</strong></div>
          <div className="student-kv-row"><span>{language === 'bn' ? 'মোট দায় ও স্বত্ব' : 'Liabilities + Equity'}</span><strong>{formatTaka(result.totalLiabilitiesAndEquityPaisa, language)}</strong></div>
          <div className="student-kv-row"><span>{sStrings.workingCapitalLabel}</span><strong>{formatTaka(result.workingCapitalPaisa, language)}</strong></div>
        </div>

        <div className={`student-banner ${result.isBalanceSheetBalanced ? 'ok' : 'warn'}`} style={{ marginTop: 10 }}>
          <span>
            {result.isBalanceSheetBalanced
              ? language === 'bn' ? 'ব্যালেন্স শিট মিলেছে ✓' : 'Balance Sheet Balanced ✓'
              : language === 'bn' ? 'ব্যালেন্স শিট মেলেনি' : 'Balance Sheet Difference'}
          </span>
          {!result.isBalanceSheetBalanced && (
            <strong>{formatTaka(result.balanceDifferencePaisa, language)}</strong>
          )}
        </div>

        <h4 className="student-subheading">{language === 'bn' ? 'প্রধান আর্থিক অনুপাত' : 'Key Ratios'}</h4>
        <div className="student-ratio-grid">
          <div className="student-ratio-chip"><span>Current</span><strong>{formatRatio(result.currentRatio)}</strong></div>
          <div className="student-ratio-chip"><span>Quick</span><strong>{formatRatio(result.quickRatio)}</strong></div>
          <div className="student-ratio-chip"><span>GP Margin</span><strong>{formatRatio(result.grossProfitMarginPct, '%')}</strong></div>
          <div className="student-ratio-chip"><span>NP Margin</span><strong>{formatRatio(result.netProfitMarginPct, '%')}</strong></div>
          <div className="student-ratio-chip"><span>Debt/Equity</span><strong>{formatRatio(result.debtToEquityRatio)}</strong></div>
          <div className="student-ratio-chip"><span>ROE</span><strong>{formatRatio(result.returnOnEquityPct, '%')}</strong></div>
        </div>

        <p className="student-note-box">
          {getLocalizedText(result.cashFlowProfitDifferenceNote, language)}
        </p>
      </section>
    </div>
  );
}

export function InventoryValuationTool({ language, sStrings }: WorkshopToolProps) {
  const [method, setMethod] = useState<StudentInventoryMethod>('FIFO');
  const [events, setEvents] = useState<StudentInventoryEvent[]>(() => getSampleInventoryEvents());
  const [newLabel, setNewLabel] = useState('');
  const [newType, setNewType] = useState<InventoryEventType>('PURCHASE');
  const [newQty, setNewQty] = useState('');
  const [newCost, setNewCost] = useState('');

  const result = useMemo(
    () => calculateInventoryValuation(method, events),
    [method, events]
  );

  const handleAddEvent = () => {
    const qty = parseIntSafe(newQty, 0);
    if (qty <= 0) return;
    const label = newLabel.trim() || `${newType === 'PURCHASE' ? 'Purchase' : 'Sale'} #${events.length + 1}`;
    const unitCostPaisa = newType === 'PURCHASE' ? parseTakaSafe(newCost) : 0;
    setEvents((prev) => [...prev, { label, type: newType, quantity: qty, unitCostPaisa }]);
    setNewLabel('');
    setNewQty('');
    setNewCost('');
  };

  return (
    <div className="student-stack">
      <section className="card compact-card">
        <div className="card-header-row">
          <h3 className="card-heading">{sStrings.inventoryTitle}</h3>
          <button
            type="button"
            className="btn-secondary btn-sm"
            onClick={() => setEvents(getSampleInventoryEvents())}
          >
            {sStrings.loadSampleInventoryLabel}
          </button>
        </div>

        <div className="filter-chip-row">
          {(['FIFO', 'WEIGHTED_AVERAGE'] as const).map((m) => (
            <button
              key={m}
              type="button"
              className={`chip-btn ${method === m ? 'active' : ''}`}
              onClick={() => setMethod(m)}
              data-testid={`inv_method_${m.toLowerCase()}`}
            >
              {getLocalizedText(INVENTORY_METHOD_LABELS[m], language)}
            </button>
          ))}
        </div>

        <div className="student-field-grid">
          <label className="form-field">
            <span className="form-label">{language === 'bn' ? 'বিবরণ' : 'Label'}</span>
            <input
              className="text-input"
              value={newLabel}
              onChange={(e) => setNewLabel(e.target.value)}
              placeholder={sStrings.eventLabelPlaceholder}
            />
          </label>
          <label className="form-field">
            <span className="form-label">{language === 'bn' ? 'ধরন' : 'Type'}</span>
            <select
              className="text-input"
              value={newType}
              onChange={(e) => setNewType(e.target.value as InventoryEventType)}
            >
              <option value="PURCHASE">{sStrings.purchaseLabel}</option>
              <option value="SALE">{sStrings.saleLabel}</option>
            </select>
          </label>
          <label className="form-field">
            <span className="form-label">{sStrings.qtyLabel}</span>
            <input className="text-input" value={newQty} onChange={(e) => setNewQty(e.target.value)} inputMode="numeric" />
          </label>
          {newType === 'PURCHASE' && (
            <label className="form-field">
              <span className="form-label">{sStrings.unitCostLabel}</span>
              <input className="text-input" value={newCost} onChange={(e) => setNewCost(e.target.value)} inputMode="decimal" />
            </label>
          )}
        </div>

        <button type="button" className="btn-secondary" onClick={handleAddEvent} data-testid="inv_add_event_btn">
          <Plus size={16} aria-hidden="true" />
          {sStrings.addEventLabel}
        </button>

        {events.length > 0 && (
          <div className="student-event-list">
            {events.map((ev, idx) => (
              <div key={`${ev.label}-${idx}`} className="student-event-row">
                <div>
                  <strong>{ev.label}</strong>
                  <span className="muted-meta">
                    {ev.type === 'PURCHASE' ? sStrings.purchaseLabel : sStrings.saleLabel} •{' '}
                    {localizeNumber(ev.quantity, language)}
                    {ev.type === 'PURCHASE' ? ` @ ${formatTaka(ev.unitCostPaisa, language)}` : ''}
                  </span>
                </div>
                <button
                  type="button"
                  className="icon-btn"
                  aria-label={sStrings.removeLineLabel}
                  onClick={() => setEvents((prev) => prev.filter((_, i) => i !== idx))}
                >
                  <Trash2 size={16} aria-hidden="true" />
                </button>
              </div>
            ))}
          </div>
        )}
      </section>

      <section className="card compact-card">
        {result.error && (
          <div className="student-banner warn" style={{ marginBottom: 10 }}>
            <span>{getLocalizedText(result.error, language)}</span>
          </div>
        )}

        <div className="student-kv-list">
          <div className="student-kv-row"><span>{sStrings.cogsLabel}</span><strong>{formatTaka(result.costOfGoodsSoldPaisa, language)}</strong></div>
          <div className="student-kv-row"><span>{sStrings.endingUnitsLabel}</span><strong>{localizeNumber(result.endingUnits, language)}</strong></div>
          <div className="student-kv-row highlight"><span>{sStrings.endingValueLabel}</span><strong>{formatTaka(result.endingInventoryValuePaisa, language)}</strong></div>
        </div>

        {result.steps.length > 0 && (
          <div className="student-table-wrap">
            <table className="student-table">
              <thead>
                <tr>
                  <th>{language === 'bn' ? 'ঘটনা' : 'Event'}</th>
                  <th>{sStrings.qtyLabel}</th>
                  <th>{language === 'bn' ? 'মূল্য' : 'Cost'}</th>
                  <th>{language === 'bn' ? 'অবশিষ্ট একক' : 'Rem. Units'}</th>
                  <th>{language === 'bn' ? 'অবশিষ্ট মূল্য' : 'Rem. Value'}</th>
                </tr>
              </thead>
              <tbody>
                {result.steps.map((step, i) => (
                  <tr key={`${step.label}-${i}`}>
                    <td>{step.label}</td>
                    <td>{localizeNumber(step.quantity, language)}</td>
                    <td>{formatTaka(step.transactionCostPaisa, language)}</td>
                    <td>{localizeNumber(step.remainingUnits, language)}</td>
                    <td>{formatTaka(step.remainingValuePaisa, language)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </div>
  );
}
