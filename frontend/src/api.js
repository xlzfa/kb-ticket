import { log } from './store';

/**
 * 统一请求封装：自动解析 {code,message,data} 返回体，并写入调用日志。
 */
export async function api(path, options = {}, silent = false) {
  const method = options.method || 'GET';
  const started = performance.now();

  let response;
  try {
    response = await fetch(path, options);
  } catch (error) {
    if (!silent) log(`${method} ${path} → 网络错误：${error.message}`);
    throw new Error('网络错误，请确认后端已启动');
  }

  const text = await response.text();
  let body = null;
  try {
    body = text ? JSON.parse(text) : null;
  } catch {
    body = text;
  }

  const cost = Math.round(performance.now() - started);
  if (!silent) {
    const pretty = typeof body === 'string' ? body : JSON.stringify(body, null, 2);
    log(`${method} ${path} → HTTP ${response.status} (${cost}ms)\n${pretty}`);
  }

  if (!response.ok) {
    const suffix = response.status === 404 ? '（接口未实现或路径错误）' : '';
    throw new Error(`HTTP ${response.status}${suffix}`);
  }

  if (body && typeof body === 'object' && 'code' in body && body.code !== 200) {
    throw new Error(body.message || `业务错误 code=${body.code}`);
  }

  return body && typeof body === 'object' && 'data' in body ? body.data : body;
}
