export function getRoleHome(role) {
  switch (role) {
    case 'DONOR':
      return '/donor';
    case 'RECIPIENT':
      return '/recipient';
    case 'VOLUNTEER':
      return '/verification';
    case 'ADMIN':
      return '/reports';
    default:
      return '/';
  }
}

export function isPublicAuthRequest(error) {
  const requestUrl = error?.config?.url || '';
  return /\/auth\/(login|register)(?:[?#]|$)/.test(requestUrl);
}

export function shouldRedirectToLogin(error, pathname) {
  return error?.response?.status === 401 && !isPublicAuthRequest(error) && pathname !== '/login';
}
