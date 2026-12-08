import {
  HomeFilled,
  Collection,
  FolderOpened,
  Warning,
  DataAnalysis,
  Setting,
  OfficeBuilding,
  Stamp,
  Bell,
  Files,
} from '@element-plus/icons-vue'
export type ViewKind =
  | 'Home'
  | 'Archives'
  | 'Categories'
  | 'Cases'
  | 'Messages'
  | 'Organization'
  | 'System'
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
export const groups = [
  {
    name: '工作空间',
    icon: HomeFilled,
    pages: [
      item('home', '工作台', 'Home', 'dashboard:read'),
      item('messages', '消息接收', 'Messages', 'dashboard:read'),
    ],
  },
  {
    name: '古名物档案',
    icon: Collection,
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
      item('changes', '产权变更', 'Cases', 'workflow:read'),
    ],
  },
  {
    name: '文物数字资源',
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
      item('report', '隐患上报', 'Cases', 'workflow:write'),
      item('review', '隐患上报审核', 'Cases', 'workflow:review'),
      item('rectify', '隐患处置', 'Cases', 'workflow:write'),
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
    pages: [item('guardians', '文保员名册', 'Organization', 'organization:read')],
  },
  {
    name: '系统管理',
    icon: Setting,
    pages: [
      item('users', '用户管理', 'System', 'system:user:manage'),
      item('roles', '角色权限', 'System', 'system:role:manage'),
      item('audits', '操作日志', 'System', 'system:audit:read'),
    ],
  },
]
export const pages = groups.flatMap((g) => g.pages)
export const quickIcons = {
  archives: Files,
  resources: FolderOpened,
  hazards: Warning,
  messages: Bell,
}
