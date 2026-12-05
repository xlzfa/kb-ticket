export const DOC_STATUS = {
  0: ['待处理', 'muted'],
  1: ['处理中', 'info'],
  2: ['就绪', 'ok'],
  3: ['失败', 'bad'],
};

export const TICKET_STATUS = {
  0: ['待处理', 'warn'],
  1: ['处理中', 'info'],
  2: ['已完成', 'ok'],
};

export function statusInfo(map, status) {
  return map[status] || ['未知', 'muted'];
}

export function fmtTime(value) {
  if (!value) return '-';
  return String(value).replace('T', ' ').slice(0, 19);
}
