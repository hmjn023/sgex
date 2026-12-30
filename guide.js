const filters = document.querySelector('#filters');
if (filters) {
    const params = new URLSearchParams(location.search);
    for (const field of filters.querySelectorAll('input,select')) {
        field.value = params.get(field.name) || '';
    }
    function filter() {
        const form = new FormData(filters);
        const words = form.get('q').toLowerCase().trim().split(/\s+/);
        let count = 0;
        for (const section of document.querySelectorAll('.catalog section')) {
            let visible = 0;
            for (const card of section.querySelectorAll('.recipe')) {
                const text = (card.textContent + ' ' + 'sgex:' + card.id.replaceAll('--', '/') + ' ' + (card.dataset.alias || '')).toLowerCase();
                const mod = card.querySelector('.caption span').textContent.split(' ・ ')[0];
                card.hidden = (form.get('group') && card.dataset.group !== form.get('group'))
                    || (form.get('mod') && mod !== form.get('mod'))
                    || !words.every(word => text.includes(word));
                if (!card.hidden) visible++;
            }
            section.hidden = !visible;
            count += visible;
        }
        document.querySelector('output').textContent = count ? count + '件' : '一致するレシピがありません。条件を変えてください。';
        const query = new URLSearchParams([...form].filter(([,v]) => v)).toString();
        history.replaceState(null, '', location.pathname + (query ? '?' + query : ''));
    }
    filters.addEventListener('input', filter);
    filters.addEventListener('submit', event => event.preventDefault());
    filters.addEventListener('reset', () => requestAnimationFrame(filter));
    filter();
}
const viewer = document.createElement('dialog');
viewer.innerHTML = '<form method="dialog"><a target="_blank" rel="noopener">原寸で開く ↗</a><button>閉じる ×</button></form><img alt=""><p></p>';
document.body.append(viewer);
document.addEventListener('click', event => {
    const link = event.target.closest('a[href$=".webp"],a[href$=".png"]');
    if (!link || viewer.contains(link) || event.ctrlKey || event.metaKey || event.shiftKey) return;
    event.preventDefault();
    const image = viewer.querySelector('img');
    image.src = viewer.querySelector('a').href = link.href;
    image.alt = link.querySelector('img').alt;
    viewer.querySelector('p').textContent = link.querySelector('b')?.textContent
        || link.parentElement.querySelector('figcaption')?.textContent || image.alt;
    viewer.showModal();
});
viewer.addEventListener('click', event => {
    if (event.target === viewer) viewer.close();
});
