'use strict';
let devices=[],picked='',printCount=0,batchIndex=0,rows=[],presentProof;
const prefsPrint={darkness:160,dither:false,flip:false};
let destinationRequest=0;
function printStock(){
  if(!el('stockWidth'))return doc;
  return ['',+el('stockWidth').value,+el('stockHeight').value,el('stockRound').checked];
}
function loadedPaper(){
  const m=profile(),w=Math.min(m.max,doc[1]),h=doc[3]?w:doc[2];
  return `<details id="stockPanel" class="hint">
    <summary class="spread wrap"><b>${t('Loaded paper')}</b><span id="stockSize"></span>${icon('chevron-down')}</summary>
    <div class="stack" style="padding-top:12px">
      <div class="flex">
        ${field(t('Height')+' (mm)',inputNumber('stockHeight',h,10,150))}
        ${field(t('Length')+' (mm)',inputNumber('stockWidth',w,20,m.max))}
      </div>
      ${check('stockRound','Round',doc[3])}
      ${check('enlarge','Enlarge to fit',false)}
      <small>${t('Changes here only affect this print.')}</small>
    </div></details>`;
}
function specText(m){
  const area=m.dots===384||m.dpi===300?48:72;
  const type=m.continuous?(m.id==='TP-P300'?'80 mm · '+t('Continuous'):t('53 mm continuous rolls only')):t('Gap');
  return `<strong>${m.id}</strong> · ${m.dpi} dpi · ${type}<br>${t('Length')} 20–${m.max} mm · ${t('Height')} 10–150 mm<br>${t('Printable')} ≤ ${area} mm · ${m.dots} ${t('dots')}`;
}
function targetChoices(){
  return `<div class="flex">${field('Destination',`<select id="device"><option value="">${t('No printer selected')}</option></select>`)}
      ${ib('refreshTargets','refresh-cw','Refresh','style="align-self:end"')}</div>`;
}
async function refreshTargets(){
  const request=++destinationRequest;
  const field=el('device');
  const previous=pickTarget()||dest;
  const next=await host('list');
  if(request!==destinationRequest||el('device')!==field)return;
  devices=next;field.length=1;
  for(const [i,d] of devices.entries()){
    const name=d.kind==='Bluetooth'&&d.model==='M220'?'M220 · '+d.name:d.name;
    const option=new Option(d.kind+' · '+name,i);
    option.disabled=d.model==='unsupported';field.add(option);
    if(previous&&d.key===previous.key&&!option.disabled)field.value=String(i);
  }
  if(!devices.length)field.options[0].textContent=t('No paired printer found');
  field.onchange=()=>{
    const option=pickTarget();
    if(el('models')&&option?.model){picked=option.model;renderModels();}
    resetCheck();
    if(el('proof'))refreshProof();
  };
  resetCheck();
  if(el('proof'))refreshProof();
}
function pickTarget(){
  return el('device')?.value?devices[+el('device').value]:null;
}
function renderModels(){
  const m=models.find(x=>x.id===picked);
  el('models').innerHTML=models.map(x=>actButton('model:'+x.id,x.id==='TP-P300'?'Meva TP-P300':x.id,x.id===picked)).join('');
  el('spec').innerHTML=specText(m);
  const target=pickTarget();
  if(target?.model&&target.model!==picked)el('device').value='';
  resetCheck();
}
function resetCheck(){
  if(!el('probe'))return;
  el('probe').disabled=!pickTarget();
  el('linkStatus').textContent='';
}
async function checkConnection(){
  const target=pickTarget(),probe=el('probe'),status=el('linkStatus');
  if(!target||!probe||probe.disabled)return;
  status.className='muted';
  status.textContent=t('Checking connection…');
  probe.disabled=true;
  const field=el('device'),refresh=$('[data-act="refreshTargets"]');
  field.disabled=refresh.disabled=true;
  try{
    const reply=await host('checkConnection',{target:target.key});
    if(target===pickTarget())status.textContent=t(reply);
  }catch(e){
    if(target===pickTarget()){
      status.className='alert';
      status.textContent=t(e.message);
    }
  }finally{
    field.disabled=refresh.disabled=false;
    probe.disabled=!pickTarget();
  }
}
async function printerDialog(){
  picked=current;
  show('Printer setup',`<div><h3>${t('Printer model')}</h3><div id="models" class="options" style="margin-top:12px"></div></div>
    <div id="spec" class="hint"></div>${targetChoices()}
    <div class="flex wrap">${button('checkConnection','Check connection','refresh-cw','btn','id="probe" disabled')}
      <small id="linkStatus" role="status"></small></div>
    <p>${t('For an M220, select Bluetooth if the printer is paired. Windows RAW uses the installed queue.')}</p>
    <small>${t('Experimental')} · ${t('Print one test copy first.')}</small>
    ${button('applyModel','Apply','check','primary')}`,510);
  renderModels();await refreshTargets();
}
function setProfile(){
  current=picked;dest=pickTarget();remember();close();
  if(doc){el('model').innerHTML=icon('printer')+current;inspector();}
  else home(page,group,batchStart);
}
function defaultField(d,index){
  const choices=d[4].map((a,i)=>i).filter(i=>editable(d[4][i])&&!invisible(d[4][i])&&!locked(d[4][i]));
  if(choices.includes(index))return index;
  const texts=choices.filter(i=>d[4][i][0]==='text');
  return texts.sort((i,j)=>d[4][j][5]-d[4][i][5])[0]??choices[0]??-1;
}
function printDialog(batch=false){
  if(!doc[4].length){toast(t('Add a layer to start.'));return;}
  const adjustStock=doc[1]>profile().max;
  const idx=defaultField(doc,selected);
  if(idx<0)batch=false;
  batchIndex=0;rows=[];
  const opts=doc[4].map((a,i)=>editable(a)&&!invisible(a)&&!locked(a)?`<option value="${i}" ${idx===i?'selected':''}>${esc(nameOf(a))}</option>`:'').join('');
  show('Print preview',`<div class="preview">
    <div class="stack">
      <div class="proofArea" id="proof"></div>
      <div class="spread">
        <small id="density"></small>
        <div class="flex" id="pager" dir="ltr">${ib('prev','arrow-left','Back')}<b id="page"></b>${ib('next','arrow-right','Next')}</div>
      </div>
      <div class="spread"><label for="darkness">${t('Darkness')}</label><input id="darkness" class="grow" type="range" min="45" max="230" value="${prefsPrint.darkness}"><b id="cutoff"></b></div>
      <div class="spread wrap">${check('dither','Dither',prefsPrint.dither)+check('flip','Rotate 180°',prefsPrint.flip)+button('export','Export PNG','download','link')}</div>
      <p class="alert" id="printError"></p>
    </div>
    <div class="stack">
      <div class="group" id="mode">${actButton('single','Single label',!batch)+actButton('multi','Batch print',batch)}</div>
      <div id="batchPanel" class="stack" ${batch?'':'hidden'}>
        ${field('Field to change','<select id="field">'+opts+'</select>')}
        ${field('One value per line','<textarea id="values" dir="auto" maxlength="16000" placeholder="1 kΩ&#10;10 kΩ"></textarea>')}
        <div id="numberGroup">${check('number','Number bins',true)}</div>
      </div>
      <div id="singlePanel" ${batch?'hidden':''}>${field('Copies',inputNumber('copies',1,1,20))}</div>
      ${loadedPaper()}${button('calibrate','Calibrate printer','maximize-2','link')}
      <div class="hint">${specText(profile())}</div>
      ${targetChoices()}
      <small>${t('Use a compatible thermal printer only.')}</small>
      ${button('send','Print','printer','primary full','id="send" disabled')}
    </div></div>`,944);
  if(idx<0)$('[data-act="multi"]').disabled=true;
  el('stockPanel').open=adjustStock;
  for(const id of ['stockWidth','stockHeight','stockRound','enlarge'])el(id).oninput=refreshProof;
  for(const id of ['field','values','number','copies','darkness','dither','flip']){
    el(id).oninput=()=>{if(['field','values'].includes(id))batchIndex=0;refreshProof();};
  }
  el('stockPanel').dataset.cal='';
  refreshProof();refreshTargets().catch(report);
  if(batch)el('values').focus();
}
function setMode(multi){
  el('batchPanel').hidden=!multi;el('singlePanel').hidden=multi;
  $('[data-act="multi"]').classList.toggle('chosen',multi);
  $('[data-act="single"]').classList.toggle('chosen',!multi);batchIndex=0;refreshProof();
  if(multi)el('values').focus();
}
function refreshProof(){
  if(!el('proof'))return;
  const multi=!el('batchPanel').hidden;
  el('stockHeight').disabled=el('stockRound').checked;
  if(el('stockRound').checked)el('stockHeight').value=el('stockWidth').value;
  const stock=printStock();
  const slot=calKey(profile(),stock);
  if(!testSheet&&el('stockPanel').dataset.cal!==slot){
   el('stockPanel').dataset.cal=slot;
   const val=calibration(profile(),stock).dark;if(val)el('darkness').value=val;
  }
  el('stockSize').textContent=dimensions(stock);
  let issue='';
  prefsPrint.darkness=+el('darkness').value;prefsPrint.flip=el('flip').checked;prefsPrint.dither=el('dither').checked;
  el('cutoff').textContent=prefsPrint.darkness;
  rows=[];presentProof=null;
  const f=+el('field').value;
  el('numberGroup').hidden=!doc[4].some((a,i)=>i!==f&&a[0]==='text'&&/^(BIN  )?[A-Z]\d{2,5}$/.test(a[1]));
  try{
    if(multi)rows=batchRows(doc,f,el('values').value,el('number').checked);
    else {
      const n=+el('copies').value;
      if(!Number.isInteger(n)||n<1||n>20)throw Error(t('Copies')+' · 1–20');
      rows=Array(n).fill(doc);
    }
  }catch(e){issue=e.message;}
  batchIndex=clamp(batchIndex,0,Math.max(0,rows.length-1));
  el('proof').replaceChildren();el('density').textContent='';
  try{
    presentProof=proof(rows[batchIndex]||doc,profile(),prefsPrint,stock,el('enlarge').checked);
    const {paper,job}=presentProof;
    const frame=document.createElement('div'),area=el('proof');
    const factor=Math.min((area.getBoundingClientRect().width-40)/paper.width,(area.getBoundingClientRect().height-40)/paper.height);
    frame.className='proofFrame';
    frame.style.width=paper.width*factor+'px';frame.style.height=paper.height*factor+'px';
    const round=stock[3]&&!profile().continuous;
    paperSurface(frame,doc[9],round);frame.style.borderRadius=round?'50%':'6px';
    frame.append(paper);area.append(frame);
    el('density').textContent=dimensions(stock)+' · '+job.width+' × '+job.height+' px';
  }catch(e){issue=t(e.message);el('proof').textContent=issue;}
  el('pager').hidden=!multi||rows.length<2;
  el('page').textContent=(batchIndex+1)+' / '+rows.length;
  $('[data-act="prev"]').disabled=!batchIndex;$('[data-act="next"]').disabled=batchIndex>=rows.length-1;
  const target=pickTarget();
  if(target?.model&&target.model!==current)issue=t('Printer mismatch. Select the matching model.');
  el('printError').textContent=issue;
  const send=el('send');
  send.disabled=!!issue||!rows.length;
  send.innerHTML=icon('printer')+(target?t(multi?'Print all':'Print')+' · '+rows.length:t('Choose printer'));
  $('[data-act="export"]').disabled=!presentProof;
}
async function exportImage(){
  const rendered=el('proof')?presentProof:proof(doc,profile(),prefsPrint);
  if(rendered&&await host('png',{data:rendered.paper.toDataURL('image/png').split(',')[1]})){
    if(el('alert')){el('alert').style.color='var(--accent)';el('alert').textContent=t('Exported');}
    else toast(t('Exported'));
  }
}
function jobsFor(documents){
  let single=null;
  return documents.map((d,i)=>{
    try{
      if(d===documents[0]&&single)return single;
      const job=proof(d,profile(),prefsPrint,el('stockWidth')?printStock():d,el('enlarge')?.checked).job;
      if(!i)single=job;return job;
    } catch(e){throw Error(t('Label')+' '+(i+1)+' · '+e.message);}
  });
}
function transferLabel(target){
  if(target.kind==='Windows RAW')return 'Queued in Windows';
  return target.model==='M220'?'M220 replied':'Transferred over Bluetooth';
}
async function send(){
  if(!pickTarget()){
    if(!devices.length)el('printError').textContent=t('Pair a printer in Windows Bluetooth settings or install a compatible RAW printer queue.');
    else {el('device').focus();el('device').showPicker?.();}
    return;
  }
  if(printing||el('send').disabled)return;
  const target=pickTarget();
  if(target.model&&target.model!==current)throw Error(t('Wrong printer model'));
  const run=runDetails();sentSoFar=0;const jobs=jobsFor(rows);printCount=jobs.length;dest=target;printing=true;
  show('Printing',`<div class="printerMotion"><section></section></div><h3 id="progress">${t('Connecting…')}</h3><p>${esc(target.kind)} · ${esc(target.name)}</p>${button('stop','Stop after this label','x','btn')}`);
  $('[data-act="close"]').disabled=true;
  try{
    const n=await host('print',{model:current,target:target.key,name:target.name,jobs});
    sentSoFar=n;const label=transferLabel(target);
    show('Print',`<h2>${t(n<jobs.length?'Stopped':label)} · ${n} / ${jobs.length}</h2><p>${esc(target.kind)} · ${esc(target.name)}</p><p>${t('Check the paper before printing again.')}</p>${button('close','Done','check','primary')}`);
  }catch(e){
    show('Print',`<p class="alert">${esc(e.message)}</p>${button('close','Close','','btn')}`);
  }finally{printing=false;run.values=run.values.split("\n").slice(0,sentSoFar).join("\n");await rememberRun(sentSoFar,run);testSheet=false;}
}
Object.assign(actions,{
  checkConnection,printer:printerDialog,model:id=>{picked=id;renderModels();},refreshTargets,applyModel:setProfile,
  preview:()=>printDialog(),batch:()=>printDialog(true),export:exportImage,
  single:()=>setMode(false),multi:()=>setMode(true),prev:()=>{batchIndex--;refreshProof();},next:()=>{batchIndex++;refreshProof();},
  send,stop:()=>host('stop')
});
