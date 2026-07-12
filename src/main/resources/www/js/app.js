(function () {
    'use strict';

    var HILINK_API_PREFIX = '/api/gameblocker';
    var API_BASE = detectApiBase();

    var state = {
        enabled: true,
        apps: [],
        categories: [],
        customDomains: []
    };

    function detectApiBase() {
        if (window.location.pathname.indexOf('/gameblocker') === 0) {
            return '';
        }
        return '';
    }

    function buildApiPath(path) {
        if (isHiLinkRuntime()) {
            return HILINK_API_PREFIX + path.replace(/^\/api/, '');
        }
        return path;
    }

    function isHiLinkRuntime() {
        return !!(window.hilink || window.HiLink || window.smartHome);
    }

    function api(method, path, body) {
        var requestPath = buildApiPath(path);

        if (window.hilink && typeof window.hilink.request === 'function') {
            return new Promise(function (resolve, reject) {
                window.hilink.request({
                    method: method,
                    url: requestPath,
                    data: body || {},
                    success: function (res) {
                        resolve(typeof res === 'string' ? JSON.parse(res) : res);
                    },
                    fail: function (err) {
                        reject(err);
                    }
                });
            });
        }

        return fetch(API_BASE + requestPath, {
            method: method,
            headers: body ? { 'Content-Type': 'application/json' } : {},
            body: body ? JSON.stringify(body) : null
        }).then(function (res) { return res.json(); });
    }

    function showToast(msg) {
        var toast = document.getElementById('toast');
        toast.textContent = msg;
        toast.classList.add('show');
        setTimeout(function () { toast.classList.remove('show'); }, 2500);
    }

    function updateStatusUI(data) {
        state.enabled = data.enabled;
        document.getElementById('toggleEnabled').checked = data.enabled;
        document.getElementById('domainCount').textContent = data.blockedDomainCount || 0;
        document.getElementById('rulesStatus').textContent = data.rulesApplied ? '已生效' : '未生效';

        var backend = document.getElementById('routerBackend');
        if (backend) {
            backend.textContent = data.routerBackend || '-';
        }

        var blockedApps = state.apps.filter(function (a) { return a.blocked; }).length;
        document.getElementById('appCount').textContent = blockedApps || '-';

        if (data.blockWebsites !== undefined) {
            document.getElementById('blockWebsites').checked = data.blockWebsites;
        }
        if (data.blockApps !== undefined) {
            document.getElementById('blockApps').checked = data.blockApps;
        }
        if (data.blockAllDevices !== undefined) {
            document.getElementById('blockAllDevices').checked = data.blockAllDevices;
        }
    }

    function renderAppList() {
        var container = document.getElementById('appList');
        container.innerHTML = '';

        state.apps.forEach(function (app) {
            var div = document.createElement('div');
            div.className = 'item';
            div.innerHTML =
                '<div class="item-info">' +
                '<div class="item-name">' + app.name + '</div>' +
                '<div class="item-meta">' + app.package + ' · ' + app.domainCount + ' 个域名</div>' +
                '</div>' +
                '<label class="switch">' +
                '<input type="checkbox" ' + (app.blocked ? 'checked' : '') + '>' +
                '<span class="slider"></span>' +
                '</label>';

            div.querySelector('input').addEventListener('change', function (e) {
                api('POST', '/api/app/toggle', { appId: app.id, block: e.target.checked })
                    .then(function (res) {
                        if (res.code === 0) {
                            state.apps = res.data;
                            renderAppList();
                            loadStatus();
                        }
                    });
            });
            container.appendChild(div);
        });
    }

    function renderCategoryList() {
        var container = document.getElementById('categoryList');
        container.innerHTML = '';

        state.categories.forEach(function (cat) {
            var div = document.createElement('div');
            div.className = 'item';
            div.innerHTML =
                '<div class="item-info">' +
                '<div class="item-name">' + cat.name + '</div>' +
                '<div class="item-meta">' + cat.domainCount + ' 个域名</div>' +
                '</div>' +
                '<label class="switch">' +
                '<input type="checkbox" ' + (cat.blocked ? 'checked' : '') + '>' +
                '<span class="slider"></span>' +
                '</label>';

            div.querySelector('input').addEventListener('change', function (e) {
                api('POST', '/api/category/toggle', { categoryId: cat.id, block: e.target.checked })
                    .then(function (res) {
                        if (res.code === 0) {
                            state.categories = res.data;
                            renderCategoryList();
                            loadStatus();
                        }
                    });
            });
            container.appendChild(div);
        });
    }

    function renderDomainList() {
        var container = document.getElementById('domainList');
        container.innerHTML = '';

        if (state.customDomains.length === 0) {
            container.innerHTML = '<p class="hint">暂无自定义域名</p>';
            return;
        }

        state.customDomains.forEach(function (domain) {
            var div = document.createElement('div');
            div.className = 'domain-item';
            div.innerHTML =
                '<span>' + domain + '</span>' +
                '<button class="btn-remove">删除</button>';

            div.querySelector('.btn-remove').addEventListener('click', function () {
                api('DELETE', '/api/domain/' + encodeURIComponent(domain))
                    .then(function (res) {
                        if (res.code === 0) {
                            state.customDomains = res.data;
                            renderDomainList();
                            loadStatus();
                            showToast('域名已删除');
                        }
                    });
            });
            container.appendChild(div);
        });
    }

    function loadStatus() {
        api('GET', '/api/status').then(function (res) {
            if (res.code === 0) {
                updateStatusUI(res.data);
            }
        });
    }

    function loadAll() {
        Promise.all([
            api('GET', '/api/status'),
            api('GET', '/api/apps'),
            api('GET', '/api/categories'),
            api('GET', '/api/domains')
        ]).then(function (results) {
            if (results[0].code === 0) updateStatusUI(results[0].data);
            if (results[1].code === 0) {
                state.apps = results[1].data;
                renderAppList();
            }
            if (results[2].code === 0) {
                state.categories = results[2].data;
                renderCategoryList();
            }
            if (results[3].code === 0) {
                state.customDomains = results[3].data;
                renderDomainList();
            }
        }).catch(function () {
            showToast('连接插件服务失败，请确认插件已安装并运行');
        });
    }

    function initTabs() {
        var tabs = document.querySelectorAll('.tab');
        tabs.forEach(function (tab) {
            tab.addEventListener('click', function () {
                tabs.forEach(function (t) { t.classList.remove('active'); });
                document.querySelectorAll('.tab-content').forEach(function (c) {
                    c.classList.remove('active');
                });
                tab.classList.add('active');
                document.getElementById('tab-' + tab.getAttribute('data-tab')).classList.add('active');
            });
        });
    }

    function initEvents() {
        document.getElementById('toggleEnabled').addEventListener('change', function (e) {
            api('POST', '/api/toggle', { enabled: e.target.checked }).then(function (res) {
                if (res.code === 0) {
                    updateStatusUI(res.data);
                    showToast(e.target.checked ? '游戏拦截已开启' : '游戏拦截已关闭');
                }
            });
        });

        ['blockWebsites', 'blockApps', 'blockAllDevices'].forEach(function (id) {
            document.getElementById(id).addEventListener('change', function (e) {
                var body = {};
                body[id] = e.target.checked;
                api('POST', '/api/config', body).then(function (res) {
                    if (res.code === 0) {
                        updateStatusUI(res.data);
                        showToast('设置已更新');
                    }
                });
            });
        });

        document.getElementById('addDomainBtn').addEventListener('click', function () {
            var input = document.getElementById('domainInput');
            var domain = input.value.trim();
            if (!domain) return;
            api('POST', '/api/domain/add', { domain: domain }).then(function (res) {
                if (res.code === 0) {
                    state.customDomains = res.data;
                    renderDomainList();
                    loadStatus();
                    showToast('域名已添加');
                    input.value = '';
                }
            });
        });

        document.getElementById('domainInput').addEventListener('keypress', function (e) {
            if (e.key === 'Enter') {
                document.getElementById('addDomainBtn').click();
            }
        });
    }

    initTabs();
    initEvents();
    loadAll();
})();
