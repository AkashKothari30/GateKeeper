const CFG={management:'http://localhost:8081',gateway:'http://localhost:8080',analytics:'http://localhost:8082',token:'',role:'',organizationId:null,paths:{login:'/api/auth/login',organizations:'/api/platform/organizations',tenantOrganization:'/api/tenant/organization',platformRoutes:'/api/platform/routes',tenantRoutes:'/api/tenant/routes',routes:'/api/tenant/routes',summary:'/api/analytics/summary',timeseries:'/api/analytics/timeseries',tenantAnalytics:id=>`/api/analytics/tenants/${encodeURIComponent(id)}`,routeAnalytics:id=>`/api/analytics/routes/${encodeURIComponent(id)}`,health:'/actuator/health'}};
const $=id=>document.getElementById(id);let organizations=[],routes=[],toastTimer,editingOrganizationId=null;
function toast(s){$('toast').textContent=s;$('toast').classList.add('show');clearTimeout(toastTimer);toastTimer=setTimeout(()=>$('toast').classList.remove('show'),3200)}
function safe(v){return String(v??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]))}
function get(o,keys,f='—'){for(const k of keys){let v=o;for(const p of k.split('.'))v=v?.[p];if(v!==undefined&&v!==null&&v!=='')return v}return f}
function arr(d){if(Array.isArray(d))return d;for(const k of ['data','content','items','results','organizations','routes'])if(Array.isArray(d?.[k]))return d[k];return []}
function persist(){localStorage.setItem('gkConfig',JSON.stringify({management:CFG.management,gateway:CFG.gateway,analytics:CFG.analytics,token:CFG.token,role:CFG.role,organizationId:CFG.organizationId}))}
function loadSettings(){try{const s=JSON.parse(localStorage.getItem('gkConfig')||'{}');CFG.management=s.management||CFG.management;CFG.gateway=s.gateway||CFG.gateway;CFG.analytics=s.analytics||CFG.analytics;CFG.token=s.token||'';CFG.role=s.role||'';CFG.organizationId=s.organizationId??null}catch{}$('managementUrl').value=CFG.management;$('gatewayUrl').value=CFG.gateway;$('analyticsUrl').value=CFG.analytics;$('jwtToken').value=CFG.token}
async function api(base,path,opt={}){const headers={Accept:'application/json',...(opt.headers||{})};if(CFG.token)headers.Authorization='Bearer '+CFG.token;if(opt.body)headers['Content-Type']='application/json';let r;try{r=await fetch(base+path,{...opt,headers})}catch(e){throw Error('Cannot reach '+base+'. Check service status and CORS settings.')}const t=await r.text();let d;try{d=t?JSON.parse(t):{}}catch{d=t}if(!r.ok)throw Error(r.status+' '+r.statusText+': '+(typeof d==='string'?d:(d.message||d.error||JSON.stringify(d))));return d}

function decodeJwt(token){try{const p=token.split('.')[1].replace(/-/g,'+').replace(/_/g,'/');return JSON.parse(decodeURIComponent(atob(p).split('').map(c=>'%'+c.charCodeAt(0).toString(16).padStart(2,'0')).join('')))}catch{return {}}}
function applyRoleUI(){const platform=CFG.role==='PLATFORM_ADMIN';document.querySelectorAll('[data-page="tenants"]').forEach(x=>x.classList.toggle('hidden',!platform));if($('addOrg'))$('addOrg').classList.toggle('hidden',!platform);if($('addTenant'))$('addTenant').classList.toggle('hidden',!platform);if($('userRole'))$('userRole').textContent=platform?'Platform Admin':'Tenant Admin'}

function showApp(){$('loginScreen').classList.add('hidden');$('appShell').classList.remove('hidden');const u=localStorage.getItem('gkUser')||'Administrator';$('userName').textContent=u;$('userInitial').textContent=u[0].toUpperCase();$('topAvatar').textContent=u[0].toUpperCase();applyRoleUI();loadDashboard();health()}
async function login(e){e.preventDefault();$('loginError').textContent='';CFG.token='';$('loginBtn').disabled=true;$('loginBtn').querySelector('span').textContent='Signing in…';const username=$('username').value.trim(),password=$('password').value;try{const d=await api(CFG.management,CFG.paths.login,{method:'POST',body:JSON.stringify({username,password})});const token=get(d,['token','accessToken','jwt','data.token','data.accessToken'],null);if(!token)throw Error('Login response has no JWT token. Check LoginResponse fields.');const claims=decodeJwt(token);CFG.token=token;CFG.role=String(get(d,['role','data.role'],claims.role||'')).replace(/^ROLE_/,'').toUpperCase();CFG.organizationId=get(d,['organizationId','data.organizationId'],claims.organizationId??null);if(!['PLATFORM_ADMIN','TENANT_ADMIN'].includes(CFG.role))throw Error('Login response/JWT role missing or unsupported: '+CFG.role);if(CFG.role==='TENANT_ADMIN'&&CFG.organizationId==null)throw Error('Tenant Admin JWT must contain organizationId.');persist();localStorage.setItem('gkUser',username);showApp();toast('Login successful')}catch(x){$('loginError').textContent=x.message}finally{$('loginBtn').disabled=false;$('loginBtn').querySelector('span').textContent='Sign in'}}
function logout(){CFG.token='';localStorage.removeItem('gkConfig');localStorage.removeItem('gkUser');$('appShell').classList.add('hidden');$('loginScreen').classList.remove('hidden');$('password').value='';$('username').value=''}
function page(p){document.querySelectorAll('.page').forEach(x=>x.classList.toggle('active',x.id==='page-'+p));document.querySelectorAll('.nav').forEach(x=>x.classList.toggle('active',x.dataset.page===p));$('breadcrumb').textContent=document.querySelector('.nav[data-page="'+p+'"]')?.textContent.trim()||p;$('sidebar').classList.remove('open');if(p==='organizations')loadOrganizations();if(p==='routes')loadRoutes();if(p==='tenants')loadTenants();if(p==='analytics')loadAnalytics();if(p==='services')health()}
function rows(id,data,fn,n){$(id).innerHTML=data.length?data.map(fn).join(''):`<tr><td colspan="${n}" class="empty-cell">No records found.</td></tr>`}
async function loadOrganizations(){try{if(CFG.role==='PLATFORM_ADMIN'){organizations=arr(await api(CFG.management,CFG.paths.organizations))}else{const own=await api(CFG.management,CFG.paths.tenantOrganization);organizations=own?[own]:[]}renderOrganizations();$('orgStat').textContent=organizations.length}catch(e){$('orgRows').innerHTML=`<tr><td colspan="4" class="empty-cell">${safe(e.message)} — check ${CFG.paths.organizations}</td></tr>`;$('orgStat').textContent='—'}}

function renderOrganizations(){
  const q = $('orgSearch').value.toLowerCase();
  const a = organizations.filter(x => JSON.stringify(x).toLowerCase().includes(q));
  $('orgCount').textContent = a.length + ' records';

  rows('orgRows', a, o => {
    const id = get(o,['id','organizationId']);
    const status = String(get(o, ['status'], 'UNKNOWN')).toUpperCase();
    const actions = CFG.role === 'PLATFORM_ADMIN'
      ? `<td><div class="actions">
           <button type="button" class="btn secondary" data-org-admin="${safe(id)}">Admin</button>
           <button type="button" class="btn secondary" data-org-edit="${safe(id)}">Edit</button>
           <button type="button" class="btn secondary" data-org-delete="${safe(id)}">Delete</button>
         </div></td>`
      : '<td>—</td>';

    return `
      <tr>
        <td><b>${safe(get(o,['name','organizationName','displayName']))}</b></td>
        <td>${safe(get(o,['slug']))}</td>
        <td>
          ${CFG.role === 'PLATFORM_ADMIN' ? `<select class="status-select" data-org-status data-id="${safe(id)}" aria-label="Change organization status">${['PENDING','ACTIVE','SUSPENDED'].map(v=>`<option value="${v}" ${v===status?'selected':''}>${v}</option>`).join('')}</select>` : `<span class="pill">${safe(status)}</span>`}
        </td>
        <td>${safe(id)}</td>
        ${actions}
      </tr>
    `;
  }, 5);
}

function openOrganizationForm(org=null){
  editingOrganizationId = org ? String(get(org,['id','organizationId'])) : null;
  $('orgForm').reset();
  $('orgName').value = org ? get(org,['name','organizationName','displayName'],'') : '';
  $('orgSlug').value = org ? get(org,['slug'],'') : '';
  if($('orgDescription')) $('orgDescription').value = '';
  $('orgFormTitle').textContent = org ? 'Edit organization' : 'Create organization';
  $('orgForm').querySelector('button[type="submit"]').textContent = org ? 'Save changes' : 'Create organization';
  $('orgFormBox').classList.remove('hidden');
  $('orgName').focus();
}

async function deleteOrganization(org){
  const id = get(org,['id','organizationId'],null);
  const name = get(org,['name','organizationName','displayName'],'this organization');
  if(!confirm(`Soft-delete ${name}? Its tenant administrator will no longer be able to log in.`)) return;
  try{
    await api(CFG.management,`/api/platform/organizations/${encodeURIComponent(id)}`,{method:'DELETE'});
    toast('Organization deleted');
    await loadOrganizations();
  }catch(err){toast('Organization delete failed: '+err.message)}
}

async function manageOrganizationAdmin(org){
  const id = get(org,['id','organizationId'],null);
  if(id==null) return toast('Organization ID is missing');
  let admin=null;
  try{
    admin=await api(CFG.management,`/api/platform/organizations/${encodeURIComponent(id)}/tenant-admin`);
  }catch(err){
    if(!/^404\\b/.test(err.message) && !/^204\\b/.test(err.message)){
      return toast('Could not load tenant admin: '+err.message);
    }
  }

  if(admin){
    const adminAction=prompt('Tenant admin exists. Type EDIT or DELETE (or CANCEL):','EDIT');
    if(adminAction===null) return;
    const choice=adminAction.trim().toUpperCase();
    if(choice==='DELETE'){
      if(!confirm('Delete the tenant administrator for this organization?')) return;
      try{
        await api(CFG.management,`/api/platform/organizations/${encodeURIComponent(id)}/tenant-admin`,{method:'DELETE'});
        toast('Tenant admin deleted');
        await loadTenants();
      }catch(err){toast('Tenant admin delete failed: '+err.message)}
      return;
    }
    if(choice!=='EDIT') return toast('Enter EDIT or DELETE');
  }

  const username=prompt('Tenant admin username:',admin?.username||'');
  if(username===null) return;
  if(!username.trim()) return toast('Username cannot be empty');

  const password=prompt(admin?'New password (leave blank to keep current password):':'Set tenant admin password (minimum 8 characters):','');
  if(password===null) return;
  if(!admin && password.length<8) return toast('Password must contain at least 8 characters');

  const currentEnabled=admin?.enabled!==false;
  const statusText=prompt('Account status: enter ACTIVE or DISABLED:',currentEnabled?'ACTIVE':'DISABLED');
  if(statusText===null) return;
  const status=statusText.trim().toUpperCase();
  if(!['ACTIVE','DISABLED'].includes(status)) return toast('Status must be ACTIVE or DISABLED');

  const body={username:username.trim(),enabled:status==='ACTIVE'};
  if(password.trim()) body.password=password;
  if(!admin && !body.password) return toast('Password is required for a new tenant admin');

  try{
    await api(CFG.management,`/api/platform/organizations/${encodeURIComponent(id)}/tenant-admin`,{
      method:admin?'PUT':'POST',
      body:JSON.stringify(body)
    });
    toast(admin?'Tenant admin updated':'Tenant admin created');
    await loadTenants();
  }catch(err){toast('Tenant admin save failed: '+err.message)}
}

async function loadRoutes(){try{const routePath=CFG.role==='PLATFORM_ADMIN'?CFG.paths.platformRoutes:CFG.paths.tenantRoutes;routes=arr(await api(CFG.management,routePath));renderRoutes();$('routeStat').textContent=routes.length}catch(e){$('routeRows').innerHTML=`<tr><td colspan="6" class="empty-cell">${safe(e.message)} — check ${CFG.role==='PLATFORM_ADMIN'?CFG.paths.platformRoutes:CFG.paths.tenantRoutes}</td></tr>`;$('routeStat').textContent='—'}}
function renderRoutes(){const q=$('routeSearch').value.toLowerCase(),a=routes.filter(x=>JSON.stringify(x).toLowerCase().includes(q));$('routeCount').textContent=a.length+' records';rows('routeRows',a,o=>`<tr><td><b>${safe(get(o,['name','routeName']))}</b></td><td>${safe(get(o,['allowedMethods','method','httpMethod']))}</td><td>${safe(get(o,['pathPattern','path','routePath']))}</td><td>${safe(get(o,['targetBaseUrl','targetUrl','uri','url','target']))}</td><td>${safe(get(o,['requestsPerMinute'],'Unlimited'))}</td><td><span class="pill">${safe((get(o,['active'],true)?'ACTIVE':'INACTIVE'))}</span></td><td>${safe(get(o,['id','routeId']))}</td></tr>`,7)}
async function loadTenants(){
  if(CFG.role!=='PLATFORM_ADMIN'){
    $('tenantRows').innerHTML='<tr><td colspan="5" class="empty-cell">Only Platform Admin can view tenant admins.</td></tr>';
    $('tenantStat').textContent='—';
    return;
  }
  $('tenantRows').innerHTML='<tr><td colspan="5" class="empty-cell">Loading tenant admins…</td></tr>';
  try{
    if(!organizations.length) organizations=arr(await api(CFG.management,CFG.paths.organizations));
    const results=await Promise.all(organizations.map(async org=>{
      const orgId=get(org,['id','organizationId'],null);
      if(orgId==null) return null;
      try{
        const admin=await api(CFG.management,`/api/platform/organizations/${encodeURIComponent(orgId)}/tenant-admin`);
        return admin?{...admin,organizationName:get(org,['name','organizationName','displayName']),organizationId:admin.organizationId??orgId}:null;
      }catch(err){
       if (/^404\b/.test(err.message) || /^204\b/.test(err.message)) {
    return null;
}
        throw new Error(`Organization ${orgId}: ${err.message}`);
      }
    }));
    const tenants=results.filter(Boolean);
    const q=($('tenantSearch')?.value||'').toLowerCase();
    const filtered=tenants.filter(t=>JSON.stringify(t).toLowerCase().includes(q));
    $('tenantRows').innerHTML=filtered.length?filtered.map(t=>`<tr><td><b>${safe(get(t,['username','name','email']))}</b></td><td>${safe(get(t,['organizationName']))}</td><td>${safe(get(t,['role'],'TENANT_ADMIN'))}</td><td><span class="pill">${safe(String(get(t,['status','accountStatus','approvalStatus','adminStatus','state'],t.enabled===false?'DISABLED':'ACTIVE')).toUpperCase())}</span></td><td>${safe(get(t,['id']))}</td><td><button type="button" class="btn secondary" data-tenant-edit data-org-id="${safe(t.organizationId)}" data-username="${safe(get(t,['username','name','email'],''))}" data-enabled="${t.enabled!==false}">Edit</button> <button type="button" class="btn secondary" data-tenant-delete data-org-id="${safe(t.organizationId)}">Delete</button></td></tr>`).join(''):'<tr><td colspan="6" class="empty-cell">No tenant admins found.</td></tr>';
    $('tenantStat').textContent=tenants.length;
  }catch(e){
    $('tenantRows').innerHTML=`<tr><td colspan="5" class="empty-cell">${safe(e.message)}</td></tr>`;
    $('tenantStat').textContent='—';
  }
}
async function loadDashboard(){await Promise.all([loadOrganizations(),loadRoutes()]);await loadTenants();try{const d=await api(CFG.analytics,CFG.paths.summary);$('requestStat').textContent=get(d,['totalRequests','total','requestCount','data.totalRequests'])}catch{$('requestStat').textContent='—'}}
async function health(){const defs=[['Management API',CFG.management,CFG.paths.health],['Smart Gateway',CFG.gateway,CFG.paths.health],['Analytics API',CFG.analytics,'/api/analytics/health']],out=await Promise.all(defs.map(async([name,url,healthPath])=>{try{await api(url,healthPath);return{name,url,ok:true}}catch(e){return{name,url,ok:false,error:e.message}}}));const n=out.filter(x=>x.ok).length;$('connectionDot').classList.toggle('good',n>0);$('connectionText').textContent=n+'/3 services reachable';$('serviceList').innerHTML=out.map(x=>`<div class="service"><span>◉</span><span><b>${safe(x.name)}</b><small>${safe(x.url)}</small></span><i class="${x.ok?'good':''}"></i></div>`).join('');$('healthCards').innerHTML=out.map(x=>`<article class="panel health-card"><small class="${x.ok?'good':'bad'}">${x.ok?'● REACHABLE':'● UNAVAILABLE'}</small><h3>${safe(x.name)}</h3><p>${safe(x.url)}</p><p>${safe(x.error||'Health endpoint responded.')}</p></article>`).join('')}
function analyticsSummary(d){const n=k=>{const v=Number(get(d,k,NaN));return Number.isFinite(v)?v:NaN};let total=n(['totalRequests','total','requestCount','data.totalRequests']),ok=n(['successfulRequests','successCount','successful']),fail=n(['failedRequests','failedCount','failureCount']),rate=n(['successRate','successPercentage']),lat=n(['averageLatency','avgLatency','averageResponseTime']);if(Number.isFinite(rate)&&rate<=1)rate*=100;if(!Number.isFinite(rate)&&total>0&&Number.isFinite(ok))rate=ok/total*100;$('aTotal').textContent=Number.isFinite(total)?total.toLocaleString('en-IN'):'—';$('aSuccess').textContent=Number.isFinite(rate)?rate.toFixed(1)+'%':'—';$('aFailed').textContent=Number.isFinite(fail)?fail.toLocaleString('en-IN'):'—';$('aLatency').textContent=Number.isFinite(lat)?lat.toFixed(1)+' ms':'—'}
function draw(d){const a=Array.isArray(d)?d:get(d,['data','items','content','timeSeries','series','results'],[]);if(!Array.isArray(a)||!a.length){$('chart').textContent='No time-series points returned.';return}const v=a.map((x,i)=>({label:get(x,['label','timestamp','time','date','hour'],i+1),n:Number(get(x,['requests','requestCount','count','totalRequests','value','total'],0))||0})),max=Math.max(1,...v.map(x=>x.n)),pts=v.map((x,i)=>({x:20+i*860/Math.max(1,v.length-1),y:12+165*(1-x.n/max),...x})),line=pts.map((p,i)=>(i?'L':'M')+p.x+' '+p.y).join(' ');$('chart').innerHTML=`<svg viewBox="0 0 900 210" preserveAspectRatio="none"><path d="M20 55H880 M20 110H880 M20 165H880" stroke="#302b40" stroke-dasharray="4 6" fill="none"/><path d="${line}" stroke="#a184ff" stroke-width="3" fill="none" stroke-linecap="round"/>${pts.map(p=>`<circle cx="${p.x}" cy="${p.y}" r="3.5" fill="#d8c9ff"><title>${safe(p.label)}: ${p.n}</title></circle>`).join('')}</svg>`}
async function loadAnalytics(){try{analyticsSummary(await api(CFG.analytics,CFG.paths.summary))}catch(e){toast('Analytics summary: '+e.message)}try{draw(await api(CFG.analytics,CFG.paths.timeseries+'?range='+$('range').value))}catch(e){$('chart').textContent='Time-series: '+e.message}}
async function lookup(type,id,out){if(!id.trim())return toast('Enter an ID');out.textContent='Loading…';try{const p=type==='tenant'?CFG.paths.tenantAnalytics(id):CFG.paths.routeAnalytics(id);out.textContent=JSON.stringify(await api(CFG.analytics,p),null,2)}catch(e){out.textContent=e.message}}
async function changeOrganizationStatus(e){const select=e.target.closest('select[data-org-status]');if(!select)return;const org=organizations.find(x=>String(get(x,['id','organizationId']))===String(select.dataset.id));if(!org)return;const previous=String(get(org,['status'],'PENDING')).toUpperCase();const next=select.value;if(next===previous)return;select.disabled=true;try{await api(CFG.management,`/api/platform/organizations/${encodeURIComponent(select.dataset.id)}/status`,{method:'PATCH',body:JSON.stringify({status:next})});org.status=next;toast('Organization status updated: '+next)}catch(err){select.value=previous;toast('Status update failed: '+err.message)}finally{select.disabled=false}}
function bind(){ $('loginForm').onsubmit=login;$('orgRows').addEventListener('change',changeOrganizationStatus);
  $('orgRows').addEventListener('click',e=>{
    const edit=e.target.closest('[data-org-edit]');
    const admin=e.target.closest('[data-org-admin]');
    const del=e.target.closest('[data-org-delete]');
    const id=(edit||admin||del)?.dataset.orgEdit || (admin?.dataset.orgAdmin) || (del?.dataset.orgDelete);
    if(!id) return;
    const org=organizations.find(x=>String(get(x,['id','organizationId']))===String(id));
    if(!org) return;
    if(edit) openOrganizationForm(org);
    else if(admin) manageOrganizationAdmin(org);
    else if(del) deleteOrganization(org);
  });$('togglePassword').onclick=()=>{$('password').type=$('password').type==='password'?'text':'password';$('togglePassword').textContent=$('password').type==='password'?'SHOW':'HIDE'};$('logoutBtn').onclick=logout;document.addEventListener('click',e=>{const p=e.target.closest('[data-page]');if(p)page(p.dataset.page);const h=e.target.closest('[data-hide]');if(h){$(h.dataset.hide).classList.add('hidden');if(h.dataset.hide==='orgFormBox'){editingOrganizationId=null;$('orgForm').reset();$('orgFormTitle').textContent='Create organization';$('orgForm').querySelector('button[type="submit"]').textContent='Create organization'}}});$('mobileMenu').onclick=()=>$('sidebar').classList.toggle('open');$('refreshAll').onclick=()=>{loadDashboard();health()};$('dashboardRefresh').onclick=()=>{loadDashboard();health()};$('addOrg').onclick=()=>openOrganizationForm();$('addRoute').onclick=()=>$('routeFormBox').classList.remove('hidden');$('addTenant').onclick=()=>$('tenantFormBox').classList.remove('hidden');$('loadOrgs').onclick=loadOrganizations;$('loadRoutes').onclick=loadRoutes;$('loadTenants').onclick=loadTenants;$('tenantRows').addEventListener('click',async e=>{const edit=e.target.closest('[data-tenant-edit]');const del=e.target.closest('[data-tenant-delete]');if(edit){const orgId=edit.dataset.orgId;const username=prompt('Tenant admin username:',edit.dataset.username||'');if(username===null)return;if(!username.trim())return toast('Username cannot be empty');const password=prompt('New password (leave blank to keep current password):','');if(password===null)return;const enabledText=prompt('Status: enter ACTIVE or DISABLED:',edit.dataset.enabled==='false'?'DISABLED':'ACTIVE');if(enabledText===null)return;const status=enabledText.trim().toUpperCase();if(!['ACTIVE','DISABLED'].includes(status))return toast('Status must be ACTIVE or DISABLED');try{const body={username:username.trim(),enabled:status==='ACTIVE'};if(password.trim())body.password=password;await api(CFG.management,`/api/platform/organizations/${encodeURIComponent(orgId)}/tenant-admin`,{method:'PUT',body:JSON.stringify(body)});toast('Tenant admin updated');await loadTenants()}catch(err){toast('Update failed: '+err.message)}}else if(del){const orgId=del.dataset.orgId;if(!confirm('Delete this tenant administrator?'))return;try{await api(CFG.management,`/api/platform/organizations/${encodeURIComponent(orgId)}/tenant-admin`,{method:'DELETE'});toast('Tenant admin deleted');await loadTenants()}catch(err){toast('Delete failed: '+err.message)}}});if($('tenantSearch'))$('tenantSearch').oninput=loadTenants;$('orgSearch').oninput=renderOrganizations;$('routeSearch').oninput=renderRoutes;$('orgForm').onsubmit=async e=>{
  e.preventDefault();
  const id=editingOrganizationId;
  const name=$('orgName').value.trim();
  const slug=$('orgSlug').value.trim();
  try{
    if(id){
      await api(CFG.management,`${CFG.paths.organizations}/${encodeURIComponent(id)}`,{
        method:'PUT',
        body:JSON.stringify({name,slug})
      });
      toast('Organization updated');
    }else{
      await api(CFG.management,CFG.paths.organizations,{
        method:'POST',
        body:JSON.stringify({name,slug,description:$('orgDescription').value.trim()})
      });
      toast('Organization created');
    }
    editingOrganizationId=null;
    $('orgForm').reset();
    $('orgFormBox').classList.add('hidden');
    $('orgFormTitle').textContent='Create organization';
    $('orgForm').querySelector('button[type="submit"]').textContent='Create organization';
    await loadOrganizations();
  }catch(x){toast((id?'Update':'Create')+' failed: '+x.message)}
};$('routeForm').onsubmit=async e=>{e.preventDefault();const body={name:$('routeName').value.trim(),organizationId:CFG.role==='PLATFORM_ADMIN'?Number($('routeOrgId').value):Number(CFG.organizationId),method:$('routeMethod').value,path:$('routePath').value.trim(),targetUrl:$('routeTarget').value.trim(),stripPrefix:$('stripPrefix').value==='true',status:$('routeStatus').value};try{await api(CFG.management,(CFG.role==='PLATFORM_ADMIN'?CFG.paths.platformRoutes:CFG.paths.tenantRoutes),{method:'POST',body:JSON.stringify(body)});toast('Route created');$('routeForm').reset();$('routeFormBox').classList.add('hidden');loadRoutes()}catch(x){toast('Route create failed: '+x.message)}};$('tenantForm').onsubmit=e=>{e.preventDefault();toast('Need exact Tenant Admin endpoint and DTO to connect creation safely.')};$('loadAnalytics').onclick=loadAnalytics;$('range').onchange=loadAnalytics;$('tenantAnalytics').onclick=()=>lookup('tenant',$('analyticsTenantId').value,$('tenantAnalyticsResult'));$('routeAnalytics').onclick=()=>lookup('route',$('analyticsRouteId').value,$('routeAnalyticsResult'));$('healthRefresh').onclick=health;$('saveSettings').onclick=()=>{CFG.management=$('managementUrl').value.trim().replace(/\/$/,'');CFG.gateway=$('gatewayUrl').value.trim().replace(/\/$/,'');CFG.analytics=$('analyticsUrl').value.trim().replace(/\/$/,'');CFG.token=$('jwtToken').value.trim().replace(/^Bearer\s+/i,'');persist();$('settingsMessage').textContent='Settings saved.';toast('Settings saved');health()};}
document.addEventListener('DOMContentLoaded',()=>{loadSettings();bind();$('appShell').classList.add('hidden');$('loginScreen').classList.remove('hidden')});
