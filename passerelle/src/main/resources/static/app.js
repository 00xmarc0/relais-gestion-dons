'use strict';
const $=id=>document.getElementById(id);
const labels={accueil:'Vue d’ensemble',associations:'Associations',donateurs:'Donateurs',campagnes:'Campagnes',dons:'Dons',rapports:'Rapports',utilisateurs:'Utilisateurs'};
const singular={associations:'une association',donateurs:'un donateur',campagnes:'une campagne',dons:'un don',utilisateurs:'un utilisateur'};
const schema={
 associations:{nom:'Nom',ville:'Ville',objet:'Objet'},
 donateurs:{nom:'Nom',email:'Adresse e-mail'},
 campagnes:{nom:'Nom',associationId:'Association',objectif:'Objectif (MAD)',debut:'Début',fin:'Fin'},
 dons:{donateurId:'Donateur',campagneId:'Campagne',montant:'Montant (MAD)',dateDon:'Date du don'},
 utilisateurs:{nom:'Nom',email:'Adresse e-mail',role:'Rôle',password:'Mot de passe'}
};
const relations={associationId:'associations',donateurId:'donateurs',campagneId:'campagnes'};
const money=n=>new Intl.NumberFormat('fr-MA',{maximumFractionDigits:2}).format(n)+' MAD';
const esc=v=>String(v??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
let token=sessionStorage.getItem('session'),user,page='accueil',db={},editing,report,period={debut:'',fin:''};
function signOut(){token=null;sessionStorage.removeItem('session');$('dialog').close();$('shell').hidden=true;$('login').hidden=false;$('loginForm').reset();}
async function api(path,method='GET',body){
 const res=await fetch('/api/'+path,{method,headers:{'Content-Type':'application/json',...(token?{Authorization:'Bearer '+token}:{})},body:body?JSON.stringify(body):undefined});
 if(!res.ok){if(res.status===401 && path!=='auth/login')signOut();const e=await res.json().catch(()=>({}));throw Error(e.message||({401:'Identifiants incorrects',403:'Accès réservé à l’administrateur',503:'Service en cours de démarrage'}[res.status])||'Requête refusée ('+res.status+')');}
 return res.status===204?null:res.json();
}
function nameOf(group,id){return db[group].find(x=>x.id===id)?.nom??('#'+id);}
function table(cols,rows){return '<table><thead><tr>'+cols.map(v=>'<th>'+esc(v)+'</th>').join('')+'</tr></thead><tbody>'+ (rows.length?rows.map(r=>'<tr>'+r.map(v=>'<td>'+v+'</td>').join('')+'</tr>').join(''):'<tr><td colspan="'+cols.length+'">Aucune donnée.</td></tr>')+'</tbody></table>';}
function heading(title,sub,action=''){return '<div class="heading"><div><h1>'+title+'</h1><p>'+sub+'</p></div>'+action+'</div>';}
function metrics(items){return '<div class="metrics">'+items.map(([k,v])=>'<div class="metric"><span>'+k+'</span><strong>'+v+'</strong></div>').join('')+'</div>';}
function cell(k,v){if(relations[k])return esc(nameOf(relations[k],v)); if(k==='objectif'||k==='montant')return esc(money(v));return esc(v);}
function cards(){
 const rows=db.campagnes.filter(x=>!x.archive);
 return '<div class="cards">'+(rows.length?rows.slice(-3).reverse().map(c=>{const n=report.parCampagne[c.id]||0;const pct=Math.round(100*n/c.objectif);return '<article class="card"><small>'+esc(nameOf('associations',c.associationId))+'</small><h3>'+esc(c.nom)+'</h3><p>'+esc(money(n))+' sur '+esc(money(c.objectif))+'</p><div class="bar"><i style="width:'+Math.min(100,pct)+'%"></i></div><p>'+pct+' % de l’objectif</p></article>';}).join(''):'<p>Aucune campagne.</p>')+'</div>';
}
function render(){
 $('nav').innerHTML=Object.entries(labels).filter(([k])=>k!=='utilisateurs'||user.role==='ADMIN').map(([k,v])=>'<button data-page="'+k+'" class="'+(k===page?'active':'')+'">'+v+'</button>').join('');
 const view=$('view');
 if(page==='accueil'){
 view.innerHTML=heading(labels[page],'Suivi des contributions et des campagnes associatives.')+metrics([['Montant collecté',money(report.total)],['Dons enregistrés',report.nombre],['Donateurs actifs',db.donateurs.filter(x=>!x.archive).length]])+'<h3 class="section">Campagnes à suivre</h3>'+cards()+'<div class="panel"><h3>Derniers dons enregistrés</h3>'+table(['Donateur','Campagne','Date','Montant'],db.dons.slice(0,5).map(d=>[cell('donateurId',d.donateurId),cell('campagneId',d.campagneId),esc(d.dateDon),money(d.montant)]))+'</div>';return;
 }
 if(page==='rapports'){
 const group=(map,key,title)=>'<div class="panel"><h3>'+title+'</h3>'+table([labels[key],'Total'],Object.entries(map).sort((a,b)=>b[1]-a[1]).map(([id,n])=>[esc(nameOf(key,Number(id))),money(n)]))+'</div>';
 view.innerHTML=heading('Rapports','Bilan des contributions sur la période choisie.','<button id="print">Imprimer / PDF</button>')+'<form class="filters" id="filter"><label>Du<input type="date" name="debut" value="'+period.debut+'"></label><label>Au<input type="date" name="fin" value="'+period.fin+'"></label><button>Actualiser</button></form><p class="section">Période du bilan · '+(period.debut||'origine')+' — '+(period.fin||'aujourd’hui')+'</p>'+metrics([['Montant collecté',money(report.total)],['Contributions',report.nombre],['Donateurs participants',Object.keys(report.parDonateur).length]])+group(report.parCampagne,'campagnes','Contributions par campagne')+group(report.parDonateur,'donateurs','Contributions par donateur');
 $('print').onclick=()=>window.print();$('filter').onsubmit=async e=>{e.preventDefault();const next=Object.fromEntries(new FormData(e.target));try{const result=await getReport(next);period=next;report=result;render();$('notice').textContent='';}catch(err){$('notice').textContent=err.message;}};return;
 }
 const keys=Object.keys(schema[page]).filter(k=>k!=='password');
 const archival=['associations','donateurs','campagnes'].includes(page);
 const rows=db[page].map(x=>[...keys.map(k=>cell(k,x[k])),...(archival?['<span class="pill">'+(x.archive?'Archivé':'Actif')+'</span>']:[]),x.archive?'—':'<button data-edit="'+x.id+'">Modifier</button><button data-remove="'+x.id+'">'+(archival?'Archiver':'Supprimer')+'</button>']);
 view.innerHTML=heading(labels[page],db[page].length+' fiche(s) enregistrée(s)','<button id="add">+ Ajouter '+singular[page]+'</button>')+'<div class="panel">'+table([...keys.map(k=>schema[page][k]),...(archival?['État']:[]),'Actions'],rows)+'</div>';
 $('add').onclick=()=>openEditor(null);
}
function getReport(range){const qs=new URLSearchParams(Object.entries(range).filter(([,v])=>v));return api('rapports?'+qs);}
async function refresh(){
 const groups=Object.keys(schema).filter(k=>k!=='utilisateurs'||user.role==='ADMIN');
 const result=await Promise.all([...groups.map(k=>api(k)),getReport(page==='rapports'?period:{})]);
 groups.forEach((k,i)=>db[k]=result[i]);report=result.at(-1);render();
}
async function enter(){user=await api('auth/me');page='accueil';$('who').textContent=user.nom;$('shell').hidden=false;$('login').hidden=true;await refresh();}
$('loginForm').onsubmit=async e=>{e.preventDefault();$('loginError').textContent='';try{const r=await api('auth/login','POST',Object.fromEntries(new FormData(e.target)));token=r.token;sessionStorage.setItem('session',token);await enter();}catch(err){$('loginError').textContent=err.message;$('notice').textContent=err.message;}};
$('logout').onclick=async()=>{try{await api('auth/logout','POST');signOut();}catch(err){$('notice').textContent=err.message;}};
$('nav').onclick=async e=>{if(!e.target.dataset.page)return;page=e.target.dataset.page;$('notice').textContent='';try{await refresh();}catch(err){$('notice').textContent=err.message;}};
function openEditor(x){
 editing=x;$('formError').textContent='';$('dialogTitle').textContent=(x?'Modifier ':'Ajouter ')+singular[page];
 $('fields').innerHTML=Object.entries(schema[page]).map(([k,label])=>{
 const val=x?.[k]??'',locked=x&&page==='campagnes'&&['associationId','debut','fin'].includes(k);
 const options=relations[k]?db[relations[k]].filter(a=>!a.archive||a.id===val).map(a=>[a.id,a.nom]):k==='role'?[['GESTIONNAIRE','Gestionnaire'],['ADMIN','Administrateur']]:null;
 const type=({montant:'number',objectif:'number',debut:'date',fin:'date',dateDon:'date',email:'email',password:'password'})[k]||'text';
 let field=options?'<select name="'+k+'" required '+(locked?'disabled':'')+'>'+options.map(([v,l])=>'<option value="'+esc(v)+'" '+(v===val?'selected':'')+'>'+esc(l)+'</option>').join('')+'</select>':'<input name="'+k+'" type="'+type+'" value="'+esc(val)+'" '+(locked?'readonly ':'')+(k==='password'?'minlength="10" maxlength="72" ':'')+(type==='number'?'min="0.01" step="0.01" ':'')+(!(x&&k==='password')?'required':'')+'>';
 return '<label>'+label+(x&&k==='password'?' (facultatif)':'')+field+'</label>';}).join('');$('dialog').showModal();
}
$('cancel').onclick=()=>$('dialog').close();
$('edit').onsubmit=async e=>{e.preventDefault();const input=Object.fromEntries(new FormData(e.target));if(editing&&page==='campagnes')input.associationId=editing.associationId;for(const k of Object.keys(input))if(relations[k]||k==='objectif'||k==='montant')input[k]=Number(input[k]);$('save').disabled=true;try{await api(page+(editing?'/'+editing.id:''),editing?'PUT':'POST',input);$('dialog').close();await refresh();$('notice').textContent='Fiche enregistrée.';}catch(err){$('formError').textContent=err.message;}finally{$('save').disabled=false;}};
$('view').addEventListener('click',async e=>{let id=e.target.dataset.edit;if(id)openEditor(db[page].find(x=>x.id===Number(id)));id=e.target.dataset.remove;if(id&&confirm(e.target.textContent+' cette fiche ?')){try{await api(page+'/'+id,'DELETE');await refresh();$('notice').textContent='Opération effectuée.';}catch(err){$('notice').textContent=err.message;}}});
if(token)enter().catch(err=>{$('notice').textContent=err.message;$('loginError').textContent=err.message;});
