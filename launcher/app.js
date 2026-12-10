(() => {
  const pages = [...document.querySelectorAll('.page')];
  const nav = [...document.querySelectorAll('[data-page]')];
  const title = document.getElementById('page-title');
  const status = document.getElementById('launch-status');
  const list = document.getElementById('instances-list');
  const featured = document.getElementById('featured-instance');
  const createButton = document.getElementById('create-instance');
  let instances = [];

  function showPage(name) {
    pages.forEach(page => page.classList.toggle('active', page.id === `page-${name}`));
    nav.forEach(button => {
      if (button.classList.contains('nav-item')) button.classList.toggle('active', button.dataset.page === name);
    });
    title.textContent = name === 'play' ? 'Play' : name === 'instances' ? 'Instances' : 'Settings';
  }

  nav.forEach(button => button.addEventListener('click', () => showPage(button.dataset.page)));

  function setStatus(message, isError = false) {
    status.classList.toggle('error', isError);
    status.querySelector('span:last-child').textContent = message;
  }

  function instanceCard(instance, featuredCard) {
    const card = document.createElement('article');
    card.className = `instance-card selected-instance${featuredCard ? '' : ' instance-row'}`;
    card.innerHTML = `<div class="instance-thumb"><img src="/assets/triple-t-icon.png" alt=""></div>
      <div class="instance-info"><div class="instance-name-line"><h3></h3><span class="tag selected-tag">LON CLIENT</span></div>
      <p></p><div class="instance-details"><span><i class="mini-icon version-mini">L</i></span><span><i class="mini-icon fabric-mini">F</i>Fabric</span></div></div>
      <button class="play-button"><span class="play-triangle"></span><span>Play</span></button>`;
    card.querySelector('h3').textContent = instance.name;
    card.querySelector('.instance-info p').textContent = `Minecraft ${instance.minecraftVersion} · Separate instance`;
    card.querySelector('.instance-details span:first-child').append(document.createTextNode(`Minecraft ${instance.minecraftVersion}`));
    card.querySelector('.play-button').addEventListener('click', () => launch(instance.id, card.querySelector('.play-button')));
    return card;
  }

  function renderInstances() {
    list.replaceChildren();
    featured.replaceChildren();
    if (!instances.length) {
      const empty = document.createElement('div');
      empty.className = 'loading-copy';
      empty.textContent = 'No instances yet. Create one to get started.';
      list.append(empty);
      const featuredEmpty = document.createElement('div');
      featuredEmpty.className = 'instance-card selected-instance loading-card';
      featuredEmpty.textContent = 'Create an instance to get started.';
      featured.append(featuredEmpty);
      return;
    }
    featured.append(instanceCard(instances[0], true));
    instances.forEach(instance => list.append(instanceCard(instance, false)));
  }

  async function refreshInstances() {
    try {
      const response = await fetch('/instances');
      const result = await response.json();
      if (!response.ok || !result.ok) throw new Error(result.message || 'Could not load instances.');
      instances = result.items || [];
      renderInstances();
    } catch (error) {
      list.innerHTML = '';
      const message = document.createElement('div');
      message.className = 'loading-copy';
      message.textContent = error.message || 'Could not load instances.';
      list.append(message);
      const featuredError = document.createElement('div');
      featuredError.className = 'instance-card selected-instance loading-card';
      featuredError.textContent = message.textContent;
      featured.append(featuredError);
    }
  }

  async function launch(id, button) {
    button.disabled = true;
    setStatus('Starting Minecraft…');
    try {
      const body = new URLSearchParams({ id });
      const response = await fetch('/launch', { method: 'POST', body });
      const result = await response.json();
      if (!response.ok || !result.ok) throw new Error(result.message || 'Could not start the game.');
      setStatus(result.message || 'Minecraft is starting.');
      setTimeout(() => { button.disabled = false; }, 8000);
    } catch (error) {
      setStatus(error.message || 'Could not start the game.', true);
      button.disabled = false;
    }
  }

  createButton.addEventListener('click', async () => {
    const name = window.prompt('Name your new Minecraft instance', 'Lon Client');
    if (name === null) return;
    const cleanName = name.trim();
    if (!cleanName) return;
    createButton.disabled = true;
    createButton.innerHTML = '<span>…</span> Creating';
    try {
      const response = await fetch('/create-instance', {
        method: 'POST',
        headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' },
        body: new URLSearchParams({ name: cleanName })
      });
      const result = await response.json();
      if (!response.ok || !result.ok) throw new Error(result.message || 'Could not create the instance.');
      setStatus(`${result.name} is ready.`);
      await refreshInstances();
    } catch (error) {
      setStatus(error.message || 'Could not create the instance.', true);
    } finally {
      createButton.disabled = false;
      createButton.innerHTML = '<span>＋</span> New instance';
    }
  });

  refreshInstances();
  window.addEventListener('beforeunload', () => {
    try { navigator.sendBeacon('/close', 'close'); } catch (_) { }
  });
})();
