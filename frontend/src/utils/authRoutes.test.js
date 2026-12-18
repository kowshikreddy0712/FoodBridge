import test from 'node:test';
import assert from 'node:assert/strict';
import { getRoleHome, shouldRedirectToLogin } from './authRoutes.js';

test('routes each account role to an implemented workspace', () => {
  assert.equal(getRoleHome('DONOR'), '/donor');
  assert.equal(getRoleHome('RECIPIENT'), '/recipient');
  assert.equal(getRoleHome('VOLUNTEER'), '/verification');
  assert.equal(getRoleHome('ADMIN'), '/reports');
  assert.equal(getRoleHome('UNKNOWN'), '/');
});

test('does not redirect away from a rejected login or registration request', () => {
  assert.equal(shouldRedirectToLogin({ config: { url: '/auth/login' }, response: { status: 401 } }, '/login'), false);
  assert.equal(shouldRedirectToLogin({ config: { url: '/auth/register' }, response: { status: 401 } }, '/register'), false);
});

test('redirects protected API failures to sign-in, unless already there', () => {
  const error = { config: { url: '/listings' }, response: { status: 401 } };
  assert.equal(shouldRedirectToLogin(error, '/donor'), true);
  assert.equal(shouldRedirectToLogin(error, '/login'), false);
  assert.equal(shouldRedirectToLogin({ ...error, response: { status: 403 } }, '/donor'), false);
});
