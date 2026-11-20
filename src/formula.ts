   
                                                                                    
                                                            
                                                                                            
           
   
import { PluginCommAPI, PluginFileAPI } from 'sn-plugin-lib';
import type { Element } from 'sn-plugin-lib';
import { log } from './common';
import { asResponse, dialog, elements as hostElements, insertTxn, readHostCtx } from './host';
import { t } from './i18n';
import { notipalFormula, notipalText } from './native';
import type { FormulaInk, RelayBlock, TextStyle } from './native';

const TAG = 'formula';

                            
const PEN_TYPE_FINELINER = 10;
const STROKE_PRESSURE = 1000;
                                                    
const THICKNESS_FACTOR = 130;
const THICKNESS_MIN = 300;
const THICKNESS_MAX = 900;
                                 
const MAX_ELEMENTS_PER_INSERT = 240;
                                                    
const BUILD_CONCURRENCY = 8;

                                                               
const BASE_FONT_SIZE = 36;
const BOX_TOP_INSET = 14;
const TEXT_X_INSET = 15;
                      
const INLINE_PAD = 10;
                       
const FORMULA_GAP_PAD = 8;
                                                           
const WIDTH_ADJUSTMENT = 30;
                                                  
const INLINE_MAX_LINE_RATIO = 1.38;
const INLINE_SHRINK = 0.8;

type MathBlock = Extract<RelayBlock, { type: 'math' }>;

                                                           
export function parseBlocks(json: string | undefined): RelayBlock[] | null {
  if (!json) { return null; }
  let raw: unknown;
  try {
    raw = JSON.parse(json);
  } catch (e) {
    log.w(TAG, 'blocks not parsed', e);
    return null;
  }
  if (!Array.isArray(raw)) { return null; }
  const out: RelayBlock[] = [];
  for (const b of raw as Record<string, unknown>[]) {
    if (b?.type === 'text' && typeof b.text === 'string') {
      out.push({ type: 'text', text: b.text });
    } else if (b?.type === 'math' && typeof b.tex === 'string') {
      const ink = b.ink as FormulaInk | null | undefined;
      const usable = !!ink && Array.isArray(ink.strokes) && ink.strokes.length > 0 && ink.w > 0 && ink.h > 0;
      out.push({
        type: 'math', tex: b.tex, display: b.display === true,
        approx: typeof b.approx === 'string' ? b.approx : `$${b.tex}$`,
        source: typeof b.source === 'string' ? b.source : `$${b.tex}$`,
        ink: usable ? ink : null,
      });
    }
  }
  return out.some(b => b.type === 'math' && b.ink) ? out : null;
}

                                                  
export function blocksToPlain(blocks: RelayBlock[]): string {
  let out = '';
  for (const b of blocks) {
    if (b.type === 'text') { out += b.text; continue; }
    const words = b.ink ? b.approx : b.source;
    if (!b.display) { out += words; continue; }
    out = out.replace(/[ \t]*\n*$/, '');
    out += `${out.length > 0 ? '\n' : ''}${words}\n`;
  }
  return out.replace(/\n{3,}/g, '\n\n').trim();
}

                           
export function strokeCount(blocks: RelayBlock[]): number {
  let n = 0;
  for (const b of blocks) { if (b.type === 'math' && b.ink) { n += b.ink.strokes.length; } }
  return n;
}

                  

interface Slot {
  block: MathBlock;
  ink: FormulaInk;
                            
  scale: number;
  w: number;
  h: number;
  inline: boolean;
                   
  lines: number;
                                      
  charOffset: number;
  phEnd: number;
                         
  line?: number;
  x?: number;
}

                                  
interface Part { block: RelayBlock; start: number; end: number }

export interface EmbeddedPlan {
                                                                        
  merged: string;
  slots: Slot[];
  lineStarts: number[];
                                                         
  parts: Part[];
}

                                     
type InlineChoice = { inline: boolean; scale: number };

function buildMerged(
  blocks: RelayBlock[], choices: InlineChoice[], spaceWidth: number, innerWidth: number, style: TextStyle,
): { merged: string; slots: Slot[]; parts: Part[] } {
  let merged = '';
  const slots: Slot[] = [];
  const parts: Part[] = [];
  let mi = -1;
  let afterDisplay = false;
  for (const b of blocks) {
    if (b.type === 'text' || !b.ink) {
      let words = b.type === 'text' ? b.text : b.source;
                                  
      if (afterDisplay) { words = words.replace(/^[ \t]*\n+/, ''); }
      if (words.length > 0) { afterDisplay = false; }
      parts.push({ block: b, start: merged.length, end: merged.length + words.length });
      merged += words;
      continue;
    }
    mi++;
    const choice = choices[mi];
    if (choice.inline) {
      const w = b.ink.w * choice.scale;
      const n = Math.max(2, Math.ceil((w + 2 * INLINE_PAD) / spaceWidth));
      slots.push({
        block: b, ink: b.ink, scale: choice.scale, w, h: b.ink.h * choice.scale, inline: true, lines: 0,
        charOffset: merged.length, phEnd: merged.length + n,
      });
      parts.push({ block: b, start: merged.length, end: merged.length + n });
      merged += ' '.repeat(n);
      afterDisplay = false;
      continue;
    }
    const scale = b.ink.w > innerWidth ? innerWidth / b.ink.w : 1;
    const h = b.ink.h * scale;
                                                              
    const last = slots[slots.length - 1];
    const keep = last ? (last.inline ? last.phEnd : last.charOffset + last.lines) : 0;
    merged = merged.slice(0, keep) + merged.slice(keep).replace(/[ \t]*\n*$/, '');
    for (const p of parts) {
      p.start = Math.min(p.start, merged.length);
      p.end = Math.min(p.end, merged.length);
    }
                                       
    if (merged.length > 0 && !merged.endsWith('\n')) { merged += '\n'; }
    const lines = Math.max(1, Math.ceil((h + FORMULA_GAP_PAD) / style.lineHeight));
    slots.push({
      block: b, ink: b.ink, scale, w: b.ink.w * scale, h, inline: false, lines,
      charOffset: merged.length, phEnd: merged.length,
    });
    parts.push({ block: b, start: merged.length, end: merged.length + lines });
    merged += '\n'.repeat(lines);
    afterDisplay = true;
  }
  return { merged, slots, parts };
}

   
                                                            
                         
   
export async function planEmbedded(blocks: RelayBlock[], boxWidth: number, style: TextStyle): Promise<EmbeddedPlan | null> {
  const maths = blocks.filter((b): b is MathBlock => b.type === 'math' && !!b.ink);
  if (maths.length === 0) { return null; }
  const innerWidth = Math.max(64, boxWidth - WIDTH_ADJUSTMENT - 16);
  const measureWidth = Math.max(24, boxWidth - WIDTH_ADJUSTMENT);
  const inlineMax = style.lineHeight * INLINE_MAX_LINE_RATIO;
  const choices: InlineChoice[] = maths.map(b => {
    const h = b.ink!.h;
    if (b.display) { return { inline: false, scale: 1 }; }
    if (h <= inlineMax) { return { inline: true, scale: 1 }; }
    if (h * INLINE_SHRINK <= inlineMax) { return { inline: true, scale: INLINE_SHRINK }; }
    return { inline: false, scale: 1 };
  });
  try {
    const pre = await notipalText.measureLineStarts({ text: ' ', boxWidth });
    const spaceWidth = pre.spaceWidth > 0 ? pre.spaceWidth : style.fontSize / 2;
    for (let round = 0; round <= maths.length; round++) {
      const built = buildMerged(blocks, choices, spaceWidth, innerWidth, style);
      const inlineSlots = built.slots.filter(s => s.inline);
      const measure = await notipalText.measureLineStarts({
        text: built.merged, boxWidth,
        offsets: inlineSlots.flatMap(s => [s.charOffset, Math.max(s.charOffset, s.phEnd - 1)]),
      });
      if (!(measure.lineCount > 0) || measure.lineStarts.length === 0) { return null; }
      let demoted = false;
      inlineSlots.forEach((s, i) => {
        const a = measure.offsetInfo[i * 2];
        const b = measure.offsetInfo[i * 2 + 1];
        const sameLine = !!a && !!b && a.line === b.line;
        const fits = !!a && a.x + 2 * INLINE_PAD + s.w <= measureWidth;
        if (sameLine && fits) { s.line = a.line; s.x = a.x; return; }
        const mi = maths.indexOf(s.block);
        if (mi >= 0 && choices[mi].inline) {
          choices[mi] = { inline: false, scale: 1 };
          demoted = true;
          log.i(TAG, `inline formula #${mi} takes its own line (sameLine=${sameLine} fits=${fits})`);
        }
      });
      if (!demoted) { return { merged: built.merged, slots: built.slots, lineStarts: measure.lineStarts, parts: built.parts }; }
    }
  } catch (e) {
    log.w(TAG, 'embedded layout not measured', e);
  }
  return null;
}

                                          
function lineOfOffset(lineStarts: number[], offset: number): number {
  let index = 0;
  for (let i = 0; i < lineStarts.length; i++) {
    if (lineStarts[i] <= offset) { index = i; } else { break; }
  }
  return index;
}

   
                                                                          
                                                                 
   
export function splitPlan(plan: EmbeddedPlan, maxLines: number): { head: EmbeddedPlan; rest: RelayBlock[] } | null {
  let k = Math.min(Math.floor(maxLines), plan.lineStarts.length - 1);
  for (const s of plan.slots) {
    if (s.inline) { continue; }
    const first = lineOfOffset(plan.lineStarts, s.charOffset);
    if (k > first && k < first + s.lines) { k = first; }
  }
  if (k < 1) { return null; }
  const cut = plan.lineStarts[k];
  let merged = plan.merged.slice(0, cut);
                                   
  if (merged.endsWith('\n')) { merged = merged.slice(0, -1); }
  const rest: RelayBlock[] = [];
  for (const p of plan.parts) {
    if (p.end <= cut) { continue; }
    if (p.start >= cut) { rest.push(p.block); } else { rest.push({ type: 'text', text: plan.merged.slice(cut, p.end) }); }
  }
  return {
    head: { merged, slots: plan.slots.filter(s => s.charOffset < cut), lineStarts: plan.lineStarts.slice(0, k), parts: [] },
    rest,
  };
}

   
                                                                                       
                                    
   
export async function placeEmbedded(
  plan: EmbeddedPlan, boxLeft: number, boxTop: number, style: TextStyle, alive: () => boolean,
): Promise<void> {
  const page = await currentPage();
  const topInset = Math.round(BOX_TOP_INSET * style.fontSize / BASE_FONT_SIZE);
  for (const s of plan.slots) {
    if (!alive()) { throw new Error('insert transaction ended before every formula was placed'); }
    let left: number;
    let top: number;
    if (s.inline && s.line !== undefined && s.x !== undefined) {
      left = boxLeft + TEXT_X_INSET + s.x + INLINE_PAD;
      top = boxTop + topInset + s.line * style.lineHeight + style.lineHeight / 2 - s.h / 2;
    } else {
      const gapTop = boxTop + topInset + lineOfOffset(plan.lineStarts, s.charOffset) * style.lineHeight;
      left = boxLeft + TEXT_X_INSET;
      top = gapTop + Math.max(0, (Math.max(1, s.lines) * style.lineHeight - s.h) / 2);
    }
    await insertInk(s.ink, left, top, s.scale, s.block.tex, page);
  }
  log.i(TAG, `embedded formulas placed: ${plan.slots.length} box=(${boxLeft},${boxTop})`);
}

                 

interface PageRef { filePath: string; page: number }

async function currentPage(): Promise<PageRef> {
  const [file, page] = await Promise.all([PluginCommAPI.getCurrentFilePath(), PluginCommAPI.getCurrentPageNum()]);
  const f = asResponse(file);
  const p = asResponse(page);
  if (!f?.success || typeof f.result !== 'string' || !p?.success || typeof p.result !== 'number') {
    throw new Error('current page unavailable');
  }
  return { filePath: f.result, page: p.result };
}

                                                              
function pagePoints(stroke: number[], left: number, top: number, scale: number): { x: number; y: number }[] {
  const out: { x: number; y: number }[] = [];
  for (let i = 0; i + 1 < stroke.length; i += 2) {
    const x = Math.round(left + stroke[i] * scale);
    const y = Math.round(top + stroke[i + 1] * scale);
    const last = out[out.length - 1];
    if (!last || last.x !== x || last.y !== y) { out.push({ x, y }); }
  }
  if (out.length === 1) { out.push({ x: out[0].x + 1, y: out[0].y }); }
  return out;
}

                                                                  
export async function buildInkElements(
  ink: FormulaInk, left: number, top: number, scale: number, tex: string, created: Element[],
): Promise<Element[]> {
  const thickness = Math.max(THICKNESS_MIN, Math.min(THICKNESS_MAX, Math.round(ink.pen * scale * THICKNESS_FACTOR)));
  const userData = JSON.stringify({ notipal: 'formula', tex });
  const prepared = new Array<Element | undefined>(ink.strokes.length);
  let next = 0;
  let failure: Error | null = null;
  const worker = async () => {
    while (!failure) {
      const index = next++;
      if (index >= ink.strokes.length) { return; }
      const points = pagePoints(ink.strokes[index], left, top, scale);
      if (points.length < 2) { continue; }
      const res = asResponse(await PluginCommAPI.createElement(0));
      const el = res?.success ? (res.result as Element | null | undefined) : null;
      if (!el || !el.stroke) { failure = new Error(`createElement failed: ${res?.error?.message ?? 'no stroke'}`); return; }
      created.push(el);
      el.thickness = thickness;
      el.userData = userData;
      el.stroke.penType = PEN_TYPE_FINELINER;
      el.stroke.penColor = 0;
      const [okPoints, okPressures] = await Promise.all([
        el.stroke.points.setRange(0, points.length - 1, points),
        el.stroke.pressures.setRange(0, points.length - 1, points.map(() => STROKE_PRESSURE)),
      ]);
      if (!okPoints || !okPressures) { failure = new Error('stroke points not set'); return; }
      prepared[index] = el;
    }
  };
  await Promise.all(Array.from({ length: Math.min(BUILD_CONCURRENCY, ink.strokes.length) }, () => worker()));
  if (failure) { throw failure; }
  return prepared.filter((el): el is Element => el !== undefined);
}

                                                  
export async function insertInk(
  ink: FormulaInk, left: number, top: number, scale: number, tex: string, page: PageRef,
): Promise<void> {
  const created: Element[] = [];
  try {
    const els = await buildInkElements(ink, left, top, scale, tex, created);
    for (let i = 0; i < els.length; i += MAX_ELEMENTS_PER_INSERT) {
      const batch = els.slice(i, i + MAX_ELEMENTS_PER_INSERT);
      const res = asResponse(await PluginFileAPI.insertElements(page.filePath, page.page, batch));
      if (!res?.success) { throw new Error(`insertElements failed: ${res?.error?.message ?? 'unknown'}`); }
    }
    log.i(TAG, `ink placed: ${els.length} strokes at (${Math.round(left)},${Math.round(top)}) scale=${scale}`);
  } finally {
    hostElements.releaseHostElements(created);
  }
}

                   

                                                                                    
export type MosaicItem =
  | { type: 'text'; text: string }
  | { type: 'ink'; w: number; h: number; pen: number; strokes: number[][] };

   
                                                                
              
   
export function mosaicItems(blocks: RelayBlock[], fontSize: number): MosaicItem[] {
  const items: MosaicItem[] = [];
  let words = '';
  const flush = () => {
    const text = words.replace(/\n{3,}/g, '\n\n').trim();
    words = '';
    if (text.length > 0) { items.push({ type: 'text', text }); }
  };
  const em = (v: number) => Math.round(v / fontSize * 1000) / 1000;
  for (const b of blocks) {
    if (b.type === 'text') { words += b.text; continue; }
    if (!b.ink) { words += b.source; continue; }
    if (!b.display) { words += b.approx; continue; }
    flush();
    items.push({ type: 'ink', w: em(b.ink.w), h: em(b.ink.h), pen: em(b.ink.pen), strokes: b.ink.strokes.map(s => s.map(em)) });
  }
  flush();
  return items;
}

                         

const SELF_TEST_TAG = 'FormulaSelfTest';
const SELF_TEST_SIZE = 36;
const SELF_TEST_LEFT = 100;
const SELF_TEST_TOP = 200;
const SELF_TEST_GAP = 24;
const SELF_TEST_SAMPLES = 12;
const SELF_TEST_TXN_MS = 120_000;

   
                                                                          
                                         
   
export function onSelfTest(): void {
  runSelfTest().catch(e => log.e(SELF_TEST_TAG, 'self-test failed', e));
}

async function runSelfTest(): Promise<void> {
  const ctx = await readHostCtx();
  if (ctx.surface !== 'note' || !ctx.filePath || ctx.pageSize.width <= 0 || ctx.pageSize.height <= 0) {
    await dialog.tip(t('formula_selftest_note'));
    return;
  }
  const formulas = await notipalFormula.selfTestFormulas();
  const inks: { tex: string; ink: FormulaInk }[] = [];
  let recognised = 0;
  for (const tex of formulas) {
    const json = await notipalFormula.ink(tex, true, SELF_TEST_SIZE);
    if (!json) { log.i(SELF_TEST_TAG, `tex=${tex} → not laid out`); continue; }
    const ink = JSON.parse(json) as FormulaInk;
    inks.push({ tex, ink });
    const created: Element[] = [];
    try {
      const els = await buildInkElements(ink, SELF_TEST_LEFT, SELF_TEST_TOP, 1, tex, created);
      const res = asResponse(await PluginCommAPI.recognizeElements(els, ctx.pageSize));
      const text = res?.success && typeof res.result === 'string' ? res.result.trim() : '';
      if (text) { recognised++; }
      const outcome = text || (res?.success ? '(empty)' : `failed: ${res?.error?.message ?? 'unknown'}`);
      log.i(SELF_TEST_TAG, `tex=${tex} strokes=${els.length} → text=${outcome}`);
    } catch (e) {
      log.w(SELF_TEST_TAG, `tex=${tex} failed`, e);
    } finally {
      hostElements.releaseHostElements(created);
    }
  }
  log.i(SELF_TEST_TAG, `done: ${recognised} of ${formulas.length} recognised as text`);
  try {
    await insertTxn('formula_selftest', SELF_TEST_TXN_MS, async alive => {
      const page = await currentPage();
      let top = SELF_TEST_TOP;
      for (const sample of inks.slice(0, SELF_TEST_SAMPLES)) {
        if (!alive() || top + sample.ink.h > ctx.pageSize.height - SELF_TEST_TOP) { break; }
        await insertInk(sample.ink, SELF_TEST_LEFT, top, 1, sample.tex, page);
        top += sample.ink.h + SELF_TEST_GAP;
      }
    });
  } catch (e) {
    log.w(SELF_TEST_TAG, 'samples not inserted', e);
  }
  await dialog.tip(t('formula_selftest_done', formulas.length, recognised));
}
