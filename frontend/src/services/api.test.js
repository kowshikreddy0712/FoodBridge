import test from 'node:test';
import assert from 'node:assert/strict';

globalThis.localStorage = {
  removed: false,
  getItem: () => 'stale-token',
  removeItem() {
    this.removed = true;
  },
};

const redirects = [];
globalThis.window = {
  location: {
    pathname: '/login',
    assign(path) {
      redirects.push(path);
    },
  },
};

const { default: api } = await import('./api.js');

test('rejected sign-in remains on the login page and returns the server error', async () => {
  api.defaults.adapter = async (config) => {
    const error = new Error('Request failed with status code 401');
    error.config = config;
    error.response = {
      status: 401,
      data: { detail: 'Invalid email or password' },
      config,
    };
    throw error;
  };

  await assert.rejects(
    api.post('/auth/login', { email: 'person@example.org', password: 'wrong-password' }),
    (error) => error.response.data.detail === 'Invalid email or password',
  );
  assert.deepEqual(redirects, []);
  assert.equal(localStorage.removed, false);
});

test('expired protected requests clear auth and route back to sign-in', async () => {
  localStorage.removed = false;
  window.location.pathname = '/donor';
  api.defaults.adapter = async (config) => {
    const error = new Error('Request failed with status code 401');
    error.config = config;
    error.response = { status: 401, data: {}, config };
    throw error;
  };

  await assert.rejects(api.get('/listings'));
  assert.equal(localStorage.removed, true);
  assert.deepEqual(redirects, ['/login']);
});
