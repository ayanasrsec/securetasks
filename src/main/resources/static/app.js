(() => {
  'use strict';

  const $ = (id) => document.getElementById(id);
  let token = sessionStorage.getItem('token');
  let user = sessionStorage.getItem('user');

  // ---------- helpers ----------
  function say(text, ok = false) {
    const el = $('message');
    el.textContent = text;
    el.classList.toggle('ok', ok);
  }

  async function api(path, method = 'GET', body = null) {
    const headers = { 'Content-Type': 'application/json' };
    if (token) headers.Authorization = 'Bearer ' + token;
    return fetch(path, { method, headers, body: body ? JSON.stringify(body) : undefined });
  }

  function showAuth() {
    $('auth').classList.remove('hidden');
    $('app').classList.add('hidden');
    $('hearts').classList.remove('hidden');
  }

  function showApp() {
    $('who').textContent = user;
    $('auth').classList.add('hidden');
    $('app').classList.remove('hidden');
    $('hearts').classList.add('hidden');
    loadTasks();
  }

  function logout(text) {
    token = null;
    user = null;
    sessionStorage.clear();
    showAuth();
    say(text || '');
  }

  // ---------- status badge ----------
  async function checkStatus() {
    const badge = $('status');
    try {
      const res = await fetch('/actuator/health');
      const data = await res.json();
      const up = data.status === 'UP';
      badge.textContent = up ? '● Online' : '● Problem detected';
      badge.className = 'badge ' + (up ? 'up' : 'down');
    } catch (e) {
      badge.textContent = '● Offline';
      badge.className = 'badge down';
    }
  }

  // ---------- login / register ----------
  function credentials() {
    return { username: $('username').value.trim(), password: $('password').value };
  }

  async function login() {
    const res = await api('/api/auth/login', 'POST', credentials());
    if (res.status === 401) { say('Wrong username or password.'); return false; }
    if (!res.ok) { say('Please check your username and password.'); return false; }
    const data = await res.json();
    token = data.token;
    user = credentials().username;
    sessionStorage.setItem('token', token);
    sessionStorage.setItem('user', user);
    $('password').value = '';
    say('');
    showApp();
    return true;
  }

  async function register() {
    const res = await api('/api/auth/register', 'POST', credentials());
    if (res.status === 409) { say('This username is already taken.'); return; }
    if (res.status === 400) {
      say('Username: 3-50 letters, digits, . _ -   Password: 8-72 characters.');
      return;
    }
    if (!res.ok) { say('Could not create the account. Try again.'); return; }
    say('Account created, welcome Habibi! ❤', true);
    await login();
  }

  // ---------- tasks ----------
  async function loadTasks() {
    const res = await api('/api/tasks');
    if (res.status === 401) { logout('Your session expired, please log in again.'); return; }
    if (!res.ok) { say('Could not load your tasks.'); return; }
    renderTasks(await res.json());
  }

  function renderTasks(tasks) {
    const list = $('tasks');
    list.replaceChildren();          // never innerHTML: user text is always inserted as text
    $('empty').classList.toggle('hidden', tasks.length > 0);

    for (const t of tasks) {
      const li = document.createElement('li');
      li.className = 'task' + (t.done ? ' done' : '');

      const box = document.createElement('input');
      box.type = 'checkbox';
      box.checked = t.done;
      box.setAttribute('aria-label', 'Mark "' + t.title + '" as done');
      box.addEventListener('change', () => toggle(t, box.checked));

      const text = document.createElement('div');
      const title = document.createElement('span');
      title.className = 'title';
      title.textContent = t.title;
      text.appendChild(title);
      if (t.description) {
        const desc = document.createElement('span');
        desc.className = 'desc';
        desc.textContent = t.description;
        text.appendChild(desc);
      }

      const del = document.createElement('button');
      del.type = 'button';
      del.className = 'del';
      del.textContent = 'Delete';
      del.addEventListener('click', () => remove(t.id));

      li.append(box, text, del);
      list.appendChild(li);
    }
  }

  async function addTask(event) {
    event.preventDefault();
    const body = { title: $('title').value.trim(), description: $('description').value.trim(), done: false };
    const res = await api('/api/tasks', 'POST', body);
    if (res.status === 401) { logout('Your session expired, please log in again.'); return; }
    if (!res.ok) { say('The task could not be saved.'); return; }
    $('task-form').reset();
    say('Saved ✓', true);
    loadTasks();
  }

  async function toggle(task, done) {
    const res = await api('/api/tasks/' + task.id, 'PUT',
      { title: task.title, description: task.description || '', done });
    if (!res.ok) say('Could not update the task.');
    loadTasks();
  }

  async function remove(id) {
    const res = await api('/api/tasks/' + id, 'DELETE');
    if (!res.ok) say('Could not delete the task.');
    loadTasks();
  }

  // ---------- floating hearts ----------
  function hearts() {
    if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) return;
    const box = $('hearts');
    for (let i = 0; i < 16; i++) {
      const h = document.createElement('span');
      h.className = 'float';
      h.textContent = '❤';
      h.style.left = Math.random() * 100 + '%';
      h.style.fontSize = 14 + Math.random() * 22 + 'px';
      h.style.animationDuration = 9 + Math.random() * 10 + 's';
      h.style.animationDelay = -Math.random() * 15 + 's';
      box.appendChild(h);
    }
  }

  // ---------- start ----------
  $('auth-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const btn = e.submitter;
    if (btn) btn.disabled = true;
    await login();
    if (btn) btn.disabled = false;
  });
  $('register').addEventListener('click', register);
  $('task-form').addEventListener('submit', addTask);
  $('logout').addEventListener('click', () => logout('See you soon, Habibi ❤'));

  hearts();
  checkStatus();
  if (token && user) showApp(); else showAuth();
})();
