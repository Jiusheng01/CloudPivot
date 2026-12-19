import json, copy
base='evidence/api-validation/'
cat=json.load(open('docs/research/api-validation/api-validation-results.json',encoding='utf-8'))
runs={}
for w in ['wave1','wave2','wave3','wave4']:
    d=json.load(open(base+f'live-session-{w}.json',encoding='utf-8'))
    for r in d['results']:
        r['_wave']=w
        runs[r['key']]=r
sample_session=json.load(open(base+'live-session-wave1.json',encoding='utf-8'))['session']

M={
 '/api/organization/user/info_login':['user.info_login'],
 '/api/runtime/workflow/get_work_count':['workflow.get_work_count'],
 '/api/runtime/workflow/search_workitems':['workflow.search_workitems'],
 '/api/runtime/workflow/list_finished_workitems':['workflow.list_finished_workitems'],
 '/api/runtime/workflow/search_circulates':['workflow.search_circulates'],
 '/api/runtime/workflow/list_my_workflow':['workflow.list_my_workflow'],
 '/api/runtime/app/list_apps':['app.list_apps.isMobile','app.list_apps'],
 '/api/runtime/app/list_app_groups':['app.list_app_groups.isMobile','app.list_app_groups'],
 '/api/runtime/app/list_page_apps_group':['app.list_page_apps_group'],
 '/api/runtime/app/list_apps_group':['app.list_apps_group'],
 '/api/runtime/app/list_recent_bizModel':['app.list_recent_bizModel.isMobile'],
 '/api/runtime/app/search_bizModels':['app.search_bizModels'],
 '/api/runtime/favorites/list_favorites_app':['favorites.list_favorites_app.isMobile','favorites.list_favorites_app'],
 '/api/runtime/favorites/list_recently_used_app':['favorites.list_recently_used_app.isMobile'],
 '/api/runtime/favorites/list_favorites_workflow':['favorites.list_favorites_workflow'],
 '/api/organization/department/tree':['org.department.tree','org.department.tree.byRootDept'],
 '/api/runtime/organization/department/tree':['org.runtime_department.tree','org.runtime.department.tree.byRootDept'],
 '/api/organization/department/list_user':['org.department.list_user.root'],
 '/api/runtime/organization/department/list_user':['org.runtime.department.list_user.root'],
 '/api/organization/department/get_dept_info':['org.department.get_dept_info.deptId','org.department.get_dept_info.my'],
 '/api/runtime/organization/department/get_dept_info':['org.runtime.department.get_dept_info.deptId','org.runtime.department.get_dept_info.my'],
 '/api/organization/department/get_parent_departments':['org.department.get_parent_departments.departmentId'],
 '/api/organization/department/get_user_parent_depts':['org.department.get_user_parent_depts'],
 '/api/organization/department/get_corp_root_dept_info':['org.department.root_info'],
 '/api/organization/user/departments':['org.user.departments.own','org.user.departments'],
 '/api/organization/user/tree/search':['org.user.tree_search.nonexistent'],
 '/api/runtime/organization/user/tree/search':['org.user.tree_search.runtime.nonexistent'],
 '/api/runtime/organization/user/simple_info':['org.runtime.user.simple_info.own'],
 '/api/runtime/organization/department/get_participant_tree':['org.runtime.get_participant_tree'],
 '/api/runtime/organization/user/getSelectorRange':['org.runtime.getSelectorRange.POST','org.runtime.getSelectorRange'],
 '/user/public/relatedcorp/all_corp_info':['auth.all_corp_info'],
}
resp_notes={
 '/api/organization/user/info_login':'data 为当前登录用户对象（字段含 id/username/name/departmentId/admin:false/active/managerId/gender/mobile/email/employeeNo/imgUrl/…）。本次会话账号 admin=false（普通员工）。',
 '/api/runtime/workflow/get_work_count':'data {workItemCount, finishWorkItemCount, circulateItemCount, finishCirculateItemCount, toAdminItemCount, workflowCount}',
 '/api/runtime/workflow/search_workitems':'分页包 {view, parentData, totalPages, sumLine, sumMap, totalElements, content[]}',
 '/api/runtime/workflow/list_finished_workitems':'分页包 {view, parentData, totalPages, sumLine, sumMap, totalElements, content[]}（本账号为空）',
 '/api/runtime/workflow/search_circulates':'分页包 {view, parentData, totalPages, sumLine, sumMap, totalElements, content[]}（本账号为空）',
 '/api/runtime/workflow/list_my_workflow':'data[] 数组元素 {appCode, appName, name_i18n, logoUrlId, logoUrl, size, appGroupCode, appGroupName, dataList[{id, appCode, schemaCode, code, name, fullPath, icon, type, favorites, size, dataList[]}], appList, sortKey}',
 '/api/runtime/app/list_apps':'data[] 应用对象（含 id, code, name, name_i18n, nameSpace, appGroupName, logoUrl, type, enabled, agentCode, agentId, version, appFunctionList, children[], appKey, appSecret 等；appSecret 属敏感字段，客户端不得持久化或记录）',
 '/api/runtime/app/list_app_groups':'data[] {id, code, name, name_i18n, sortKey, children, presentModels[], …}',
 '/api/runtime/app/list_page_apps_group':'data {view, parentData, totalPages, totalElements, content[]}；content[] {id, code, name, total, totalPages, children[应用对象]}',
 '/api/runtime/app/list_apps_group':'data[] 应用数组（按分组视图返回，含分组/应用信息）',
 '/api/runtime/app/list_recent_bizModel':'data[] 最近使用（本账号为空数组）',
 '/api/runtime/favorites/list_favorites_app':'data[] 收藏应用（本账号为空数组）；缺少 isMobile 时返回 errcode 50000 服务异常',
 '/api/runtime/favorites/list_favorites_workflow':'data[] 收藏流程（本账号为空数组）',
 '/api/organization/department/tree':'data {departmentList[], myDepartment[]}；部门对象字段含 id,name,code,parentId,parent,children,employees,unitType,isShow,deptType,corpId,enabled,hasPermission,isCorpRootNode,deptLevel,…（本次返回 3 个根级节点，children 为 null）',
 '/api/runtime/organization/department/tree':'data {departmentList[], myDepartment[]}；精简部门节点 {children,name,id,unitType,sortKey,leaf,code,parentDepartmentName,deptLevel,queryCode}',
 '/api/organization/department/list_user':'data[] 用户对象（字段非常完整：id,username,name,departmentId,admin,active,mobile,email,employeeNo,officePhone,identityNo,birthday,entryDate,imgUrl,…）。本次按根部门查询返回 2 人。含敏感个人信息，客户端必须字段过滤展示、不得缓存/落盘。',
 '/api/runtime/organization/department/list_user':'data[] 用户节点 {children, imgUrl, imgUrlId, departments[], parentDepartmentName, name, sortKey, id, unitType, status, departmentId, currentDeptId}',
 '/api/organization/department/get_dept_info':'data 部门对象（同 departmentList 元素结构）',
 '/api/runtime/organization/department/get_dept_info':'data 部门节点 {children,name,id,unitType,sortKey,leaf,code,parentDepartmentName,deptLevel,queryCode,managerInfo}',
 '/api/organization/department/get_parent_departments':'data[] 部门对象数组（本次 1 条，父级链）',
 '/api/organization/department/get_user_parent_depts':'data[] 部门对象数组（本次 1 条）',
 '/api/organization/user/departments':'data[] {deptName, isMain, deptId}（本次 1 条）',
 '/api/runtime/organization/user/tree/search':'data {departments[], departmentsTotal, users[], usersTotal, sortType}（不存在关键字时返回空；未做真实姓名检索以最小化隐私访问）',
 '/api/organization/user/tree/search':'data {departments[], departmentsTotal, users[], usersTotal, sortType}（不存在关键字时返回空；未做真实姓名检索）',
 '/api/runtime/organization/user/simple_info':'data 当前用户概要 {mobile,email,employeeNo,position,roleName,mainDepartmentName{name,id,type,mainDeptPath},departmentNames,relatedType,officePhone,username,entryDate,imgUrl,imgUrlId,userExtAttrModels[]}',
 '/user/public/relatedcorp/all_corp_info':'data[] 组织列表（本次 4 个：主组织+关联组织），含 corpId/corpName/mobileServerUrl 等；公开接口，不代表用户权限范围',
 '/api/organization/user/tree/search#2':None,
}
param_notes={
 '/api/runtime/app/list_apps':'isMobile=true（必填；缺失返回 10005 缺少必传参数：isMobile）',
 '/api/runtime/app/list_app_groups':'isMobile=true（必填）',
 '/api/runtime/app/list_page_apps_group':'isMobile, page, size',
 '/api/runtime/app/list_apps_group':'isMobile=true',
 '/api/runtime/app/list_recent_bizModel':'isMobile=true',
 '/api/runtime/app/search_bizModels':'searchKey（必填；本次缺失返回 10005 缺少必传参数：searchKey）',
 '/api/runtime/favorites/list_favorites_app':'isMobile=true（缺失返回 50000 服务异常）',
 '/api/organization/department/get_dept_info':'deptId（必填；用 id 参数会返回 10005 缺少必传参数：deptId）',
 '/api/runtime/organization/department/get_dept_info':'deptId + sourceType=portal',
 '/api/organization/department/get_parent_departments':'departmentId（必填；deptId 无效）',
 '/api/organization/department/get_user_parent_depts':'userId（必填）',
 '/api/organization/user/departments':'id（必填；缺失返回 10005 缺少必传参数：id）',
 '/api/runtime/organization/user/simple_info':'id（必填）',
 '/api/organization/user/tree/search':'name（关键字；可选 deptIds/roleIds/sourceType/corpId/…）',
 '/api/runtime/organization/user/tree/search':'name（关键字；sourceType=portal）',
 '/api/organization/department/list_user':'deptId（必填）；本次 page=0&size=1 未生效（返回 2 条），分页参数名待确认',
 '/api/runtime/organization/department/list_user':'deptId + sourceType=portal；分页参数名待确认',
 '/api/runtime/organization/department/get_participant_tree':'workItemId（必填；缺失返回 10005）',
 '/api/runtime/organization/user/getSelectorRange':'POST（GET 返回 40007 请求方法不正确；POST 空体返回 10009 类型转换异常，具体参数未验证）',
 '/api/organization/department/get_corp_root_dept_info':'无参调用返回 40005 权限不足（可能需参数或普通账号无权限）',
}

for rec in cat['records']:
    p=rec['path']
    keys=M.get(p)
    if not keys: continue
    live=[]
    for k in keys:
        r=runs.get(k)
        if not r: continue
        live.append({'key':k,'wave':r.get('_wave'),'http_status':r.get('http_status'),'errcode':r.get('errcode'),'errmsg':r.get('errmsg'),'response_bytes':r.get('response_bytes'),'data_kind':r.get('data_kind'),'structure':r.get('structure',[])[:80],'checked_at':r.get('checked_at')})
    if not live: continue
    ok=[x for x in live if x['http_status']==200 and x['errcode']==0]
    perm=[x for x in live if x['http_status']==200 and x['errcode']==40005]
    nf=[x for x in live if x['http_status']==404]
    part=[x for x in live if x['http_status']==200 and x.get('errcode') not in (0,40005)]
    if ok:
        rec['verification_level']='L4'
        rec['verification_result']='L4（普通账号单账号验证成功）：errcode=0，响应结构已记录；未做 L5（多账号/多组织隔离）'
    elif perm:
        rec['verification_level']='L3'
        rec['verification_result']='L3：接口存在且返回业务响应，但当前普通账号返回 errcode 40005 权限不足'
    elif nf:
        rec['verification_level']='L1'
        rec['verification_result']='实测 404：该路径在当前部署未提供（候选接口不可直接使用）'
    elif part:
        rec['verification_level']='L3'
        msgs='; '.join(sorted(set(str(x.get('errcode'))+' '+str(x.get('errmsg')) for x in part)))
        rec['verification_result']='L3：接口可达，但参数/上下文不完整（'+msgs+'）'
    if p in param_notes: rec['params']=param_notes[p]
    if p in resp_notes and resp_notes[p]: rec['response_structure']=resp_notes[p]
    rec['live_validation']=live
    rec['verified_at']='2026-12-19 21:56~22:10 (GMT+8)'
    rec['live_session_context']='调试验证包(com.quanlian.office.debug) WebView 内用户手动登录的授权会话；账号 admin=false（非管理员）；原始响应不落盘，仅保存结构摘要'

# extra records for auth endpoints verified live
def add_extra(path,name,method,module,level,result,live_key):
    r=runs.get(live_key)
    cat['records'].append({
      'id':'', 'module':module,'name':name,'path':path,'http_method':method,'source':'auth_center' if path.startswith('/user') else 'mobile_h5_runtime_code',
      'source_detail':'即时验证（经授权会话）','params':'—','required_params':'—',
      'auth':'Bearer token（或公开）','org_context':'按接口而定','response_structure':'—','error_codes':'—','pagination':'不适用','data_permission':'服务端判定',
      'read_only':True,'side_effects':'只读','verification_level':level,'verification_result':result,
      'probe_status':None,'verified_at':'2026-12-19 22:05 (GMT+8)','applicable_role':'普通用户' if path.startswith('/user') else '普通员工（admin=false 账号验证）',
      'version_risk':'中/高','evidence':['live-session-*.json'],'recommended_implementation':'由官方 H5 承载' if path.startswith('/user') else '按已验证结构评估',
      'notes':'即时验证补充记录',
      'live_validation':[{'key':live_key,'wave':r.get('_wave'),'http_status':r.get('http_status'),'errcode':r.get('errcode'),'errmsg':r.get('errmsg'),'response_bytes':r.get('response_bytes'),'data_kind':r.get('data_kind'),'structure':r.get('structure',[])[:80]}]
    })
if not any(r['path']=='/user/account/get_tenant_list' for r in cat['records']):
    add_extra('/user/account/get_tenant_list','getUserTenantList','GET','认证与会话','L4','L4：200 errcode=0；data[] {tenantId,tenantName,corpList[{corpId,name}]}（本次 1 租户 1 组织）','user.tenant_list')
if not any(r['path']=='/api/public/getKey' for r in cat['records']):
    add_extra('/api/public/getKey','H5 getRsaKey','GET','认证与会话','L3','200 公开接口，返回 {index,key}（RSA 公钥）','auth.getKey.apiHost')

for i,r in enumerate(cat['records'],1): r['id']=f'API-{i:04d}'
from collections import Counter
lv=Counter(r['verification_level'] for r in cat['records'])
cat['summary']['by_level']=dict(lv)
cat['summary']['live_validation']={
  'performed_at':'2026-12-19 21:56~22:10 GMT+8',
  'method':'在独立调试验证包（com.quanlian.office.debug）WebView 内，由用户在真机手动登录的授权会话；通过本机调试通道在页面上下文中发起只读 GET 请求',
  'account_context':'非管理员普通账号（/api/organization/user/info_login 返回 admin=false）；单账号',
  'privacy':'仅保存 HTTP 状态/errcode/errmsg/结构摘要；原始响应与个人信息未落盘；未做真实姓名批量检索',
  'evidence_files':['evidence/api-validation/live-session-wave1.json','live-session-wave2.json','live-session-wave3.json','live-session-wave4.json'],
  'summary':'27 个接口达到 L4（普通账号单账号验证成功），若干接口确认了参数要求与错误码；favorites/list_recently_used_app 实测 404；get_corp_root_dept_info 返回 40005 权限不足（当前参数/权限）',
  'not_verified':['多账号/多组织隔离（L5）','写操作（审批/提交/切换组织等）','全部 370 接口（仅验证了核心只读接口）']
}
cat['records'].sort(key=lambda r:(r['http_status'] if False else 0, r['module'], r['path']))
json.dump(cat,open('docs/research/api-validation/api-validation-results.json','w',encoding='utf-8'),ensure_ascii=False,indent=1)
print('levels',dict(lv),'total',len(cat['records']))
for r in cat['records']:
    if r['verification_level']=='L4':
        print('L4 ',r['http_method'],r['path'])
