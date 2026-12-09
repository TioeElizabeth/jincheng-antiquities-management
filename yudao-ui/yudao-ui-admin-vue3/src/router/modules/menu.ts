import {
  HomeFilled,
  Stamp,
  FolderOpened,
  Warning,
  DataAnalysis,
  Setting,
  OfficeBuilding,
} from '@element-plus/icons-vue'

export type ViewKind =
  | 'Home'
  | 'Messages'
  | 'Archives'
  | 'Cases'
  | 'Categories'
  | 'Organization'
  | 'Users'
  | 'Roles'
  | 'Audits'
  | 'Overview'

export interface MenuPage {
  id: string
  name: string
  view: ViewKind
  permission: string
}

function item(id: string, name: string, view: ViewKind, permission: string): MenuPage {
  return { id, name, view, permission }
}

/** 菜单与高保真原型逐项对应；县级视频对接按约定本期不交付。 */
export const groups = [
  {
    name: '工作台',
    icon: HomeFilled,
    pages: [
      item('home', '工作台首页', 'Home', 'dashboard:read'),
      item('messages', '消息接收', 'Messages', 'dashboard:read'),
    ],
  },
  {
    name: '古名居档案',
    icon: FolderOpened,
    pages: [
      item('archives', '档案管理', 'Archives', 'archive:read'),
      item('categories', '档案分类', 'Categories', 'archive:read'),
    ],
  },
  {
    name: '文物产权管理',
    icon: Stamp,
    pages: [
      item('property', '产权台账', 'Archives', 'archive:read'),
      item('changes', '产权变更发起', 'Cases', 'workflow:read'),
    ],
  },
  {
    name: '文物数字资源管理',
    icon: FolderOpened,
    pages: [
      item('resources', '资源目录', 'Cases', 'resource:read'),
      item('downloads', '下载审核', 'Cases', 'resource:review'),
      item('directories', '资源编目', 'Categories', 'resource:read'),
      item('upload', '资源挂接', 'Cases', 'resource:write'),
      item('publish', '资源审核', 'Cases', 'resource:review'),
    ],
  },
  {
    name: '文物隐患管理',
    icon: Warning,
    pages: [
      item('hazards', '隐患台账', 'Cases', 'workflow:read'),
      item('report', '隐患上报', 'Cases', 'hazard:write'),
      item('review', '隐患上报审核', 'Cases', 'workflow:review'),
      item('rectify', '隐患处置', 'Cases', 'hazard:write'),
      item('accept', '隐患处置审核', 'Cases', 'workflow:review'),
    ],
  },
  {
    name: '文物可视化',
    icon: DataAnalysis,
    pages: [item('overview', '文物资源总览', 'Overview', 'dashboard:read')],
  },
  {
    name: '组织架构',
    icon: OfficeBuilding,
    pages: [item('guardians', '组织架构', 'Organization', 'organization:read')],
  },
  {
    name: '系统管理',
    icon: Setting,
    pages: [
      item('users', '用户管理', 'Users', 'system:user:manage'),
      item('roles', '角色权限', 'Roles', 'system:role:manage'),
      item('audits', '操作日志', 'Audits', 'system:audit:read'),
    ],
  },
]

export const pages = groups.flatMap((g) => g.pages)
