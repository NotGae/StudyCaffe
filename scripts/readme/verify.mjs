import fs from 'node:fs';
import path from 'node:path';
const root=path.resolve(import.meta.dirname,'../..');
const read=p=>fs.readFileSync(path.join(root,p),'utf8');
const coverage=JSON.parse(read('docs/reference/coverage.json'));
const catalog=JSON.parse(read('scripts/readme/java-catalog.tmp.json'));
const errors=[];
const docs=['README.md','docs/README.md','docs/CONFIGURATION.md','docs/LOGIC.md',...coverage.referenceFiles.map(p=>'docs/reference/'+p)];
let checkedLinks=0;
for(const doc of docs){
 const text=read(doc);
 for(const match of text.matchAll(/\]\(([^\s)]+)\)/g)){
  const href=match[1]; if(/^(https?:|mailto:|#)/.test(href))continue;
  const [target,anchor]=href.split('#');
  const dest=path.resolve(root,path.dirname(doc),decodeURIComponent(target));
  if(!fs.existsSync(dest))errors.push(`${doc}: missing link ${href}`);
  else if(anchor&&/^L\d+$/.test(anchor)&&fs.statSync(dest).isFile()){
   if(+anchor.slice(1)>fs.readFileSync(dest,'utf8').split(/\r?\n/).length)errors.push(`${doc}: invalid line ${href}`);
  }
  checkedLinks++;
 }
}
const fileIndex=read('docs/reference/files.md');
for(const p of coverage.files){
 if(!fs.existsSync(path.join(root,p)))errors.push(`Missing inventory file: ${p}`);
 if(!fileIndex.includes(`](../../${p})`))errors.push(`Unlisted file: ${p}`);
}
let methodCount=0;
for(const f of catalog){
 const group=f.path.includes('/test/')?'backend-tests':'backend-'+(f.package.split('.')[3]||'entry');
 const doc=read(`docs/reference/${group}.md`);
 if(!doc.includes(`](../../${f.path})`))errors.push(`Java file undocumented: ${f.path}`);
 for(const m of f.methods){methodCount++;if(!doc.includes(`](../../${f.path}#L${m.line})`))errors.push(`Java method undocumented: ${f.path}:${m.line}`);}
}
const excluded=p=>p.startsWith('exports/')||p.startsWith('scripts/readme/');
const tsFiles=coverage.files.filter(p=>/\.(tsx?|mts|mjs|js)$/.test(p)&&!excluded(p));
for(const p of tsFiles){
 const doc=read(`docs/reference/${p.startsWith('paper-fold/')?'paper-fold':'frontend'}.md`);
 if(!doc.includes(`](../../${p})`))errors.push(`TS/JS file undocumented: ${p}`);
}
if(coverage.javaFiles!==catalog.length||coverage.javaMethods!==methodCount)errors.push('Java coverage count mismatch');
if(coverage.typescriptJavascriptFiles!==tsFiles.length)errors.push('TS/JS coverage count mismatch');
if(coverage.parseDiagnostics.length)errors.push('TypeScript syntax diagnostics present');
const envPaths=coverage.files.filter(p=>/(^|\/)\.env($|\.)/.test(p)&&!p.endsWith('.example'));
// Check documentation never links a source line inside private environment files.
for(const doc of docs)for(const p of envPaths)if(read(doc).includes(`${p}#L`))errors.push(`Private env line reference: ${doc}`);
console.log(JSON.stringify({documents:docs.length,checkedLinks,listedFiles:coverage.listedFiles,javaFiles:catalog.length,javaMethods:methodCount,tsJsFiles:tsFiles.length,tsJsFunctions:coverage.typescriptJavascriptFunctions,errors},null,2));
if(errors.length)process.exitCode=1;
