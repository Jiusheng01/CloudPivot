import json, re
from collections import Counter
raw='D:/AndroidProjects/mobile-client-research/evidence/raw/'
allm=json.load(open(raw+'mobile_api_all.json',encoding='utf-8'))
flat=json.load(open(raw+'mobile_api_flat.json',encoding='utf-8'))
methods=json.load(open(raw+'mobile_api_methods.json',encoding='utf-8'))
scan=json.load(open('evidence/api-validation/mobile_call_name_scan.json',encoding='utf-8'))['result']
lit=json.load(open('evidence/api-validation/mobile_chunk_path_refs.json',encoding='utf-8'))['refs']
p1=json.load(open('evidence/api-validation/http-probes.json',encoding='utf-8'))['probes']
p2=json.load(open('evidence/api-validation/http-probes-2.json',encoding='utf-8'))['probes']
probes={}
for p in p1+p2: probes.setdefault(p['path'],[]).append(p)

def module_of(path):
    if path.startswith('/user/'): return '认证与会话'
    if path.startswith('/api/runtime/workflow'): return '审批与待办'
    if path.startswith('/api/runtime/form'): return '动态表单'
    if path.startswith('/api/runtime/app'): return '工作台与应用'
    if path.startswith('/api/runtime/favorites'): return '常用/收藏/最近使用'
    if path.startswith('/api/runtime/query'): return '台账与查询'
    if path.startswith('/api/runtime/organization'): return '组织与通讯录(运行期)'
    if path.startswith('/api/organization/role/'): return '角色与权限(管理)'
    if path.startswith('/api/organization'): return '组织与通讯录'
    if path.startswith('/api/runtime/ai') or path.startswith('/api/ai/'): return 'AI 助理/知识库'
    if path.startswith('/api/aliyun') or path.startswith('/api/runtime/plugin'): return '附件与文件'
    if path.startswith('/api/app/businessrule') or path.startswith('/api/app/bizproperty') or path.startswith('/api/app/bizmodels'): return '设计期/后台(业务规则等)'
    if path.startswith('/api/app/apppackage'): return '设计期/后台(应用包)'
    if path.startswith('/api/app/'): return '应用元数据(共享)'
    if path.startswith('/api/system'): return '系统配置/设计期'
    if path.startswith('/api/workflow'): return '流程设计期'
    if path.startswith('/api/runtime/workflowTrust'): return '流程委托'
    if path.startswith('/api/runtime/common_comment'): return '审批常用意见'
    if path.startswith('/api/runtime/urge'): return '催办'
    if path.startswith('/api/report'): return '报表'
    if path.startswith('/api/runtime/permission'): return '权限校验'
    if path.startswith('/api/export_task'): return '导出任务'
    return '其他'

ADMIN_RE=re.compile(r'/(businessrule|bizproperty|bizmodels|apppackage/(langPack|metadata|search|trees|get|appPackage)|langPack|style/|editLocaleConfig|resource/permission|schema/template|log/|import|import_limit|import_data|second_import|export_template|convert|delete_data|delete_temporary_file|change_development_mode|publish|publishDecision|simulate|create|update|delete|enable|disable|clean|sortkeys|updateSortkey|import_progress|role/(list|childs|page|get|get_role_by_name|get_rolegroup_by_code|import_progress|checkExist|listNesting|searchNesting|childsNesting)|modifyUserInfo|deleteCanceledWorkflowInstances|pause_instance|resume_instance|activate_activity|cancel_activity|adjust_participantors|setWaterMark)')

known={
 '/api/runtime/workflow/get_work_count': ('GET','appCode, schemaCode（可选）','{errcode,errmsg,data}（未验证）','只读'),
 '/api/runtime/workflow/search_workitems': ('GET','workflowName, workflowCode, originator, unitType, batchOperate, page, size 等（页面调用推断）','分页对象（未验证）','只读'),
 '/api/runtime/workflow/list_finished_workitems': ('GET','分页/筛选参数（调用点推断）','分页对象（未验证）','只读'),
 '/api/runtime/workflow/search_circulates': ('GET','分页/筛选参数（调用点推断）','分页对象（未验证）','只读'),
 '/api/runtime/workflow/update_circulate_readed': ('POST','{circulateItemIds: []}','{errcode,errmsg,data}（未验证）','写操作（标记已读）'),
 '/api/runtime/workflow/list_my_workflow': ('GET','分页/筛选参数（调用点推断）','分页对象（未验证）','只读'),
 '/api/organization/department/tree': ('GET','deptIds, filterType, sourceType, corpId, excludeCorpId, selectUserIds, workflowInstanceId, activityCode, formRootDeptIds, queryType, startLevel','data.departmentList（调用点读取）','只读'),
 '/api/runtime/organization/department/tree': ('GET','同上（sourceType=portal 时使用运行期接口）','data.departmentList（调用点读取）','只读'),
 '/api/organization/department/list_user': ('GET','deptId, roleId, filterType, sourceType, workflowInstanceId, activityCode, formRootDeptIds, queryType, startLevel, limitType, userRanges','data[] 用户树节点（调用点读取）','只读'),
 '/api/runtime/organization/department/list_user': ('GET','同上（sourceType=portal）','data[]（调用点读取）','只读'),
 '/api/organization/user/tree/search': ('GET','name, deptIds, roleIds, filterType, sourceType, corpId, excludeCorpId, workflowInstanceId, activityCode, formRootDeptIds, queryType, startLevel, endLevel, limitType, userRanges','data.departments/users/usersTotal/departmentsTotal（调用点读取）','只读'),
 '/api/runtime/organization/user/tree/search': ('GET','同上（sourceType=portal）','同上（调用点读取）','只读'),
 '/api/runtime/organization/department/list_display_dept': ('POST','query 参数 + body（可见部门范围，调用点未完全解析）','data[]（未验证）','只读（范围校验）'),
 '/api/runtime/organization/user/list_display_user': ('POST','query 参数 + body（可见人员范围）','data[]（未验证）','只读（范围校验）'),
 '/api/runtime/organization/user/getSelectorRange': ('GET','选人范围参数（静态未解析）','未验证','只读'),
 '/api/runtime/organization/department/get_participant_tree': ('GET','流程节点参与者参数（静态未解析）','未验证','只读'),
 '/api/runtime/organization/user/simple_info': ('GET','{id}','用户简信息（未验证）','只读'),
 '/api/organization/user/info_login': ('GET','无（依赖 Bearer token）','用户信息（含加密字段，未验证；前端写入 sessionStorage.user）','只读'),
 '/api/organization/user/info': ('GET','无/用户标识（静态未解析）','用户信息（未验证）','只读'),
 '/api/organization/user/departments': ('GET','id（用户 id，可选）','用户所属部门列表（未验证）','只读'),
 '/api/organization/user/update_current_dept': ('POST','query: currentDeptId, currentDeptName','未验证','写操作（切换当前部门）'),
 '/api/runtime/app/list_apps': ('GET','静态未解析（可能含分组/分页）','应用列表（未验证）','只读'),
 '/api/runtime/app/list_app_groups': ('GET','静态未解析','应用分组（未验证）','只读'),
 '/api/runtime/favorites/list_favorites_app': ('GET','静态未解析','收藏应用（未验证）','只读'),
 '/api/runtime/favorites/list_recently_used_app': ('GET','静态未解析','最近使用应用（未验证）','只读'),
 '/api/runtime/favorites/create_favorites_app': ('POST','静态未解析','未验证','写操作（收藏）'),
 '/api/runtime/favorites/delete_favorites_app': ('POST','静态未解析','未验证','写操作（取消收藏）'),
}
def infer_method(name, path):
    m=methods.get(name)
    if m: return m
    low=path.lower()
    if any(k in low for k in ['/list','/search','/get_','/count','/tree','/info','/exist','/load']): return 'GET'
    return None

records=[]
for path in sorted(allm):
    name=allm.get(path) or next((k for k,v in flat.items() if v==path),None) or '—'
    module=module_of(path)
    if path.startswith('/user/') or path.startswith('/platform/'):
        src,role,rec='auth_center','普通用户/登录前（公开接口除外）','H5 登录/会话（客户端不直接调用）'
    elif module in ('组织与通讯录(运行期)','组织与通讯录'):
        src,role,rec='platform_org_candidate','普通员工（候选，未验证权限）','原生通讯录候选（需 L4/L5 验证）；勿脱离 H5 业务语境使用'
    elif module in ('工作台与应用','常用/收藏/最近使用','审批与待办','动态表单','台账与查询','AI 助理/知识库','附件与文件','报表','流程委托','审批常用意见','催办','导出任务','权限校验') and not (ADMIN_RE.search(path) and module not in ('动态表单','审批与待办')):
        src,role,rec='mobile_h5_runtime_code','普通员工（候选，未验证）','由官方 H5 页面承载；原生只读卡片需 L4 后再评估'
    elif ADMIN_RE.search(path):
        src,role,rec='design_time_or_admin_candidate','管理员/设计期（普通员工不应使用）','不用于移动客户端'
    else:
        src,role,rec='mobile_shared_uncertain','未确认','仅静态候选，不进入开发'
    m=infer_method(name,path)
    if path in known:
        m2,params,resp,side=known[path]
        if m2: m=m2
    else:
        params='静态未解析（见 API 定义模块 19079）' if src!='design_time_or_admin_candidate' else '静态未解析'
        resp='未验证（静态推断包络 {errcode, errmsg, data}）'
        low=path.lower()
        if m=='GET': side='只读（按 HTTP 方法静态推断）'
        elif m=='POST':
            side='疑似只读查询（POST，静态推断）' if any(k in low for k in ['search','list','query','get_','load','check','tree','count','exist','predict','preview','validate','simulate']) else '疑似写操作（POST，静态推断，需人工确认副作用）'
        else: side='未知（方法未解析）'
    ro=(m=='GET') or side.startswith('只读') or ('只读查询' in side)
    call_files=scan.get(path,{}).get('files',[]) if isinstance(scan.get(path),dict) else []
    lit_files=list(lit.get(path,{}).keys()) if path in lit else []
    ev=['mobile_js/19079.a96a18f1.js (API 定义)']
    if call_files: ev.append('mobile_call_name_scan: '+', '.join(call_files[:5]))
    if lit_files: ev.append('mobile_chunk_path_refs: '+', '.join(lit_files[:5]))
    if path in probes: ev.append('http-probes: '+'; '.join(f"{x['http_status']}/{x['auth']}" for x in probes[path]))
    level='L2' if (call_files or lit_files) else 'L1'
    notes=[]
    if call_files: notes.append('页面/组件 chunk 中存在调用名匹配（启发式，L2 待 L3 复核）')
    if lit_files: notes.append('页面/组件 chunk 中直接出现接口路径字面量（L2）')
    if path in probes:
        sts=', '.join(f"{x['http_status'] if x['http_status'] else 'timeout'}" for x in probes[path])
        notes.append(f'未认证/错误 token 网关行为已实测（{sts}）')
    if not notes: notes.append('仅 API 定义模块出现，未发现页面直接调用证据')
    # auth_center paths (not in 370 usually) won't hit this loop unless present
    records.append({
      'module':module,'name':name,'path':path,'http_method':m,
      'source':src,'source_detail':'CloudPivot 8.6.51 /mobile H5 打包 JS 静态提取（19079 API 定义模块）',
      'params':params,'required_params':'未验证（不猜测）',
      'auth':'Authorization: Bearer <token>；组织头 X-LowCode-Corpid / X-LowCode-Enginecode（有值时附带）',
      'org_context':'token 绑定的用户 + 组织头/服务端当前组织；未验证',
      'response_structure':resp,'error_codes':'401 未认证（实测同类接口）；40005 无权限（静态）；业务错误码未验证',
      'pagination':'未验证（按 page/size 参数静态推断）' if any(k in path for k in ['search','list','page','query']) else '不适用/未验证',
      'data_permission':'服务端运行时判定（静态），未验证',
      'read_only':ro,'side_effects':side,
      'verification_level':level,'verification_result':'未验证（无有效会话调用）',
      'probe_status':({'http_status':[x['http_status'] for x in probes[path]],'note':'仅验证未认证/无效 token 行为，不构成业务响应验证'} if path in probes else None),
      'verified_at':'2026-12-19',
      'applicable_role':role,'version_risk':'高：平台内部接口，无公开契约；8.6.x 补丁可能变更',
      'evidence':ev,'recommended_implementation':rec,'notes':'；'.join(notes)
    })

auth_extra=[
 ('/api/organization/user/info_login','getUserInfo (info_login)','GET','认证与会话','mobile_h5_runtime_code','L2',True,'无（依赖 Bearer token）','只读','当前登录用户信息；登录页/顶栏调用（33423/52105/72201）；返回含 admin 标志与个人信息字段',['mobile_js/33423.64c68b24.js','mobile_js/52105.3c7f18be.js','mobile_js/72201.b18815df.js','live-session-wave1.json'],'普通员工','官方 H5 承载；原生仅在需要时使用且不缓存'),
 ('/user/public/getKey','getRsaKey','GET','认证与会话','auth_center','L2',True,'无','只读','公开接口；本次实测 200，返回 {index, key}（RSA 公钥，不落盘）',['mobile_js/33423.64c68b24.js','http-probes.json (200)'],'普通用户/登录前','H5 登录'),
 ('/user/public/relatedcorp/all_corp_info','getCorpList/getDepts','GET','认证与会话','auth_center','L2',True,'无','只读','公开接口；实测 200 返回组织列表；是公开组织清单，不是用户所属组织范围，不能作为权限依据',['mobile_js/33423.64c68b24.js','mobile_js/19079.a96a18f1.js','http-probes.json (200)'],'普通用户/登录前','H5 登录'),
 ('/user/login/Authentication/get_code','login(get_code)','POST','认证与会话','auth_center','L2',False,'username, password(RSA Base64), index, url, portal, corpId, tenantId','写操作（登录会话）','历史无效凭据实测 errcode 1000；本次未用凭据调用；成功路径待有效账号验证',['mobile_js/33423.64c68b24.js','docs/api-contract.md'],'普通用户','H5 登录'),
 ('/user/login/Authentication/get_token','toGetToken','GET','认证与会话','auth_center','L2',False,'code, client_id, client_secret, redirect_uri, corpId, tenantId','写操作（签发令牌）','仅静态；未验证',['mobile_js/33423.64c68b24.js'],'普通用户','H5 登录'),
 ('/user/login/Authentication/get_refresh_token','getRefreshToken','GET','认证与会话','auth_center','L1',False,'refresh_token 等（静态）','写操作（刷新令牌）','仅静态；未验证',['mobile_js/33423.64c68b24.js'],'普通用户','H5 登录'),
 ('/user/login/Authentication/get_verification_code','getVerificationCode','POST','认证与会话','auth_center','L1',False,'手机号等（静态）','写操作（发送验证码）','仅静态；是否启用未验证',['mobile_js/33423.64c68b24.js'],'普通用户','H5 登录'),
 ('/user/logout','logout','POST','认证与会话','auth_center','L2',False,'body {redirect_uri:"/login", T:<token>}；Header Authentication: Bearer <token> + X-LowCode-*','写操作（注销会话）','H5 退出流程已在真机验证（退出后回登录页）；接口本身未带 token 直调',['mobile_js/19079.a96a18f1.js','mobile_js/31578.1667bb6a.js'],'普通用户','H5 退出（原生不直接调用）'),
 ('/user/oauth/token','getSSOToken','POST','认证与会话','auth_center','L1',False,'grant_type 等；application/x-www-form-urlencoded','写操作','OAuth2 授权码换 token；未验证',['mobile_js/19079.a96a18f1.js'],'普通用户','未纳入'),
 ('/user/login/mobile/ajax','oauthLogin','GET','认证与会话','auth_center','L1',False,'容器免登参数（静态）','写操作','钉钉/企微容器免登；普通 WebView 不可用（不伪造 UA）',['mobile_js/33423.64c68b24.js'],'容器内用户','不采用'),
 ('/platform/tenant/tenant/user/listtenant','getTenantList','GET','认证与会话','auth_center','L1',True,'静态未解析','只读','多租户选择；未验证',['mobile_js/19079.a96a18f1.js'],'普通用户','H5 登录'),
 ('/api/organization/user/update_current_dept','updateUserCurrentDept','POST','组织与通讯录','platform_org_candidate','L2',False,'query: currentDeptId, currentDeptName','写操作（用户当前部门偏好）','H5 顶栏切换当前部门；未带 token 验证',['mobile_js/19079.a96a18f1.js','mobile_js/31578.1667bb6a.js'],'普通员工（候选）','由官方 H5 承载'),
 ('/api/public/image/person/{refId}','person avatar','GET','组织与通讯录','platform_org_candidate','L2',True,'path: refId','只读','头像图片地址；未验证鉴权要求',['mobile_js (12 chunks, mobile_chunk_path_refs.json)'],'普通员工（候选）','原生通讯录/详情头像候选（需 L4）'),
]
for (path,name,m,module,src,level,ro,params,side,notes,ev,role,rec) in auth_extra:
    records.append({
      'module':module,'name':name,'path':path,'http_method':m,'source':src,'source_detail':'mobile_js 静态提取 + 既有登录研究（04-登录认证机制）',
      'params':params,'required_params':'未验证（不猜测）',
      'auth':('公开' if path in ('/user/public/getKey','/user/public/relatedcorp/all_corp_info') else ('Authentication: Bearer <token> 请求头（logout）' if path=='/user/logout' else 'Authorization: Bearer <token>')),
      'org_context':'按接口而定；未验证','response_structure':'见 04-登录认证机制.md（静态）；成功响应未验证',
      'error_codes':'历史实测：1000 账号密码错误、10001 登录失败；401 未认证（实测同类）','pagination':'不适用','data_permission':'服务端判定',
      'read_only':ro,'side_effects':side,'verification_level':level,
      'verification_result':'静态确认被 H5 使用；业务成功响应未验证' if level=='L2' else '仅静态定义',
      'probe_status':({'http_status':[x['http_status'] for x in probes[path]],'note':'未认证/公开行为实测'} if path in probes else None),
      'verified_at':'2026-12-19','applicable_role':role,
      'version_risk':'中/高：认证中心接口随平台升级可能变化','evidence':ev,'recommended_implementation':rec,'notes':notes})

seen=set(); final=[]
for r in records:
    key=(r['path'],r['http_method'])
    if key in seen: continue
    seen.add(key); final.append(r)
for i,r in enumerate(final,1): r['id']=f'API-{i:04d}'

by_level=Counter(r['verification_level'] for r in final)
by_source=Counter(r['source'] for r in final)
by_module=Counter(r['module'] for r in final)
out={
 'generated_at':'2026-12-19',
 'target':{'product':'Authine CloudPivot 8.6.51','host':'https://zc.quanlianbao.cn','mobile_entry':'/mobile/'},
 'legend':{
  'levels':{'L0':'仅有产品需求，尚未发现接口','L1':'静态代码或文档发现候选接口','L2':'确认被现有云枢页面使用（静态调用证据）',
            'L3':'使用有效授权会话完成真实请求，验证响应结构','L4':'使用普通测试账号验证功能及权限','L5':'完成多账号/多组织隔离验证及客户端真机测试'},
  'sources':{'auth_center':'认证中心 /user 接口','mobile_h5_runtime_code':'移动端 H5 运行期接口（员工业务候选）','platform_org_candidate':'组织/人员接口（通讯录候选，权限范围未验证）','design_time_or_admin_candidate':'设计期/后台管理候选（不应用于普通员工客户端）','mobile_shared_uncertain':'共享/用途未确认'},
  'note':'本文件所有记录均为静态研究（L1/L2）或未认证网关行为实测；没有任何记录达到 L3（带有效会话验证）。L3+ 需要有效授权会话，当前阻塞于 B-01。'
 },
 'summary':{'total_records':len(final),'by_level':dict(by_level),'by_source':dict(by_source),'by_module':dict(by_module.most_common()),
   'unauthenticated_http_evidence':{'files':['evidence/api-validation/http-probes.json','evidence/api-validation/http-probes-2.json'],
     'summary':'公开接口 200（/user/public/getKey、/user/public/relatedcorp/all_corp_info、/mobile/config.js）；无 token 或无效 token 的 /api/* 返回 HTTP 401 errcode 401（含 /api/organization/* 与 /api/runtime/organization/* 候选接口）；部分 /api/organization/* 请求在公网链路超时未获响应（timeout 不等于不存在）。'},
   'verified_business_records':0,
   'note':'接口发现数量（370 路径）不等于开发完成数量；达到 L4 前不允许进入原生正式开发。'
 },
 'records':final
}
json.dump(out,open('docs/research/api-validation/api-validation-results.json','w',encoding='utf-8'),ensure_ascii=False,indent=1)
print('records',len(final)); print('levels',dict(by_level)); print('sources',dict(by_source)); print('modules',dict(by_module.most_common()))
