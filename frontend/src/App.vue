<template>
  <template v-if="!token">
    <div class="modal-backdrop">
      <div class="modal">
        <h2>Вход в систему</h2>
        <div class="field">
          <label>Логин</label>
          <input v-model.trim="loginUser" placeholder="admin" @keyup.enter="login" />
        </div>
        <div class="field">
          <label>Пароль</label>
          <input v-model="loginPass" type="password" placeholder="******" @keyup.enter="login" />
          <div v-if="loginErr" class="error">{{ loginErr }}</div>
        </div>
        <div class="actions">
          <button @click="login" :disabled="loading">{{ loading ? "Вход..." : "Войти" }}</button>
        </div>
      </div>
    </div>
  </template>

  <template v-else>
    <div class="layout" :class="{ collapsed }">
      <aside class="side-panel">
        <template v-if="!collapsed">
          <div class="panel-header">
            <button class="collapse-btn" @click="collapsed = true">&laquo;</button>
            <template v-if="sel && isSelectedGeoNode && geoPanelInfo">
              <div class="panel-title">{{ geoPanelInfo.title }}</div>
              <div class="panel-meta">
                <span class="geo-badge">{{ geoPanelInfo.levelLabel }}</span>
              </div>
            </template>
            <template v-else-if="sel">
              <div class="panel-title">{{ sel.name }}</div>
              <div class="panel-meta">
                <span :class="['status', badge(sel.status)]">{{ sel.status || "unknown" }}</span>
                <span class="panel-type">{{ sel.deviceType || "-" }}</span>
                <span class="panel-ip">{{ sel.ipAddress || "-" }}</span>
              </div>
            </template>
          </div>

          <template v-if="sel && isSelectedGeoNode && geoPanelInfo">
            <div class="tab-content geo-panel">
              <div class="tab-section">
                <h4>Сведения об объекте</h4>
                <div class="geo-legend">
                  <div class="geo-legend-row">
                    <span class="geo-legend-key">Название</span>
                    <span class="geo-legend-val">{{ geoPanelInfo.title }}</span>
                  </div>
                  <div class="geo-legend-row">
                    <span class="geo-legend-key">Тип</span>
                    <span class="geo-legend-val">{{ geoPanelInfo.levelLabel }}</span>
                  </div>
                  <div v-if="geoPanelInfo.childLabel" class="geo-legend-row">
                    <span class="geo-legend-key">{{ geoPanelInfo.childLabel }}</span>
                    <span class="geo-legend-val">{{ geoPanelInfo.childCount != null ? geoPanelInfo.childCount : "—" }}</span>
                  </div>
                  <div v-if="geoPanelInfo.deviceCount != null" class="geo-legend-row">
                    <span class="geo-legend-key">Устройств в зоне</span>
                    <span class="geo-legend-val">{{ geoPanelInfo.deviceCount }}</span>
                  </div>
                </div>
                <p class="geo-hint">Двойной клик по узлу на схеме — переход внутрь уровня.</p>
              </div>
            </div>
          </template>

          <template v-else-if="sel">
            <div class="tab-bar">
              <button class="tab-btn" :class="{ active: tab === 'monitor' }" @click="tab = 'monitor'">Мониторинг</button>
              <button class="tab-btn" :class="{ active: tab === 'admin' }" @click="tab = 'admin'">Админ</button>
              <button class="tab-btn" :class="{ active: tab === 'logs' }" @click="tab = 'logs'">Логи</button>
            </div>
            <div class="tab-content">
              <template v-if="tab === 'monitor'">
                <div class="tab-section">
                  <h4>Загрузка</h4>
                  <template v-if="isOffline">
                    <div class="offline-note">Станция оффлайн. Нет актуальных данных.</div>
                  </template>
                  <template v-else>
                    <div class="gauge-row">
                      <span class="gauge-label">CPU</span>
                      <div class="gauge-track">
                        <div class="gauge-fill" :class="gColor(cpu)" :style="{ width: Math.min(100, cpu) + '%' }" />
                      </div>
                      <span class="gauge-value">{{ cpu }}%</span>
                    </div>
                    <div class="gauge-row">
                      <span class="gauge-label">RAM</span>
                      <div class="gauge-track">
                        <div class="gauge-fill" :class="gColor(ram)" :style="{ width: Math.min(100, ram) + '%' }" />
                      </div>
                      <span class="gauge-value">{{ ram }}%</span>
                    </div>
                  </template>
                </div>
                <div class="tab-section">
                  <h4>Сетевой трафик</h4>
                  <template v-if="isOffline">
                    <div class="offline-note">Нет актуальных данных</div>
                  </template>
                  <template v-else>
                    <div class="chart-container">
                      <canvas ref="trafficChart" />
                    </div>
                    <div class="traffic-current">
                      <span>IN: <b>{{ mbps(netIn) }}</b> Mbps</span>
                      <span>OUT: <b>{{ mbps(netOut) }}</b> Mbps</span>
                    </div>
                  </template>
                </div>
              </template>

              <template v-if="tab === 'admin'">
                <div class="tab-section">
                  <h4>Информация <span class="edit-hint">(двойной клик для редактирования)</span></h4>
                  <div class="kv"><span class="kv-key">Имя:</span> <span class="kv-val" @dblclick="editField('name')">{{ sel.name || "-" }}</span></div>
                  <div class="kv"><span class="kv-key">Тип:</span> <span class="kv-val-ro">{{ sel.deviceType || "-" }}</span></div>
                  <div class="kv"><span class="kv-key">Статус:</span> <span class="kv-val-ro">{{ sel.status || "-" }}</span></div>
                  <div class="kv"><span class="kv-key">IP:</span> <span class="kv-val" @dblclick="editField('ipAddress')">{{ sel.ipAddress || "-" }}</span></div>
                  <div class="kv"><span class="kv-key">MAC:</span> <span class="kv-val" @dblclick="editField('macAddress')">{{ sel.macAddress || "-" }}</span></div>
                  <div class="kv"><span class="kv-key">ОС:</span> <span class="kv-val" @dblclick="editField('operatingSystem')">{{ sel.operatingSystem || "-" }}</span></div>
                  <div class="kv"><span class="kv-key">Домен:</span> <span class="kv-val" @dblclick="editField('domainName')">{{ sel.domainName || "-" }}</span></div>
                  <div class="kv"><span class="kv-key">Подсеть:</span> <span class="kv-val" @dblclick="editField('subnetMask')">{{ sel.subnetMask || "-" }}</span></div>
                  <div class="kv"><span class="kv-key">Шлюз:</span> <span class="kv-val" @dblclick="editField('gateway')">{{ sel.gateway || "-" }}</span></div>
                  <div class="kv"><span class="kv-key">DNS:</span> <span class="kv-val" @dblclick="editField('dnsServers')">{{ sel.dnsServers || "-" }}</span></div>
                  <div class="kv"><span class="kv-key">Отдел:</span> <span class="kv-val" @dblclick="editField('department')">{{ sel.department || "-" }}</span></div>
                </div>
                <div class="tab-section">
                  <div class="editor-actions"><button @click="openRemote">Удалённое подключение</button></div>
                  <div class="editor-actions" style="margin-top:4px"><button class="btn-danger" @click="del">Удалить устройство</button></div>
                  <div v-if="saveErr" class="error">{{ saveErr }}</div>
                  <div v-if="saveOk" class="success">{{ saveOk }}</div>
                </div>
              </template>

              <template v-if="tab === 'logs'">
                <div class="log-panel">
                  <div class="log-toolbar">
                    <span class="log-count">{{ logs.length }} записей</span>
                    <div class="log-toolbar-btns">
                      <button @click="exportLogs" class="log-clear-btn">Экспорт</button>
                      <button @click="clearLogs" class="log-clear-btn">Очистить</button>
                    </div>
                  </div>
                  <div ref="logScroll" class="log-scroll">
                    <div v-for="(line, idx) in logs" :key="idx" class="log-line" :class="{ 'log-offline': line.indexOf('offline') > -1 }">{{ line }}</div>
                    <div v-if="logs.length === 0" class="offline-note">Логи пусты</div>
                  </div>
                </div>
              </template>
            </div>
          </template>
          <div v-else class="panel-empty"><div class="panel-empty-text">Выберите узел на схеме</div></div>
        </template>
        <button v-else class="collapse-btn collapsed" @click="collapsed = false">&raquo;</button>
      </aside>

      <div class="canvas-panel">
        <div class="topbar">
          <div class="topbar-left">
            <span class="title">{{ navTitle }}</span>
            <span v-if="healthSummary && healthSummary.total > 0" class="health-summary">
              Всего {{ healthSummary.total }} узлов, {{ healthSummary.online }} онлайн, {{ healthSummary.offline }} офлайн
            </span>
          </div>
          <div class="topbar-actions">
            <button class="nav-btn" @click="toggleTree" title="Дерево навигации">Навигация</button>
            <button @click="logout">Выйти ({{ profile ? (profile.displayName || profile.username) : "" }})</button>
          </div>
        </div>

        <div class="nav-bar">
          <button
            class="nav-back"
            @click="goBack"
            :disabled="navLoading || !canGoBack"
            :title="previousNavLabel ? 'Вернуться: ' + previousNavLabel : 'Назад'"
          >
            <template v-if="previousNavLabel">&larr; {{ previousNavLabel }}</template>
            <template v-else>&larr; Назад</template>
          </button>
          <span class="nav-current" :title="currentNavLabel">{{ currentNavLabel }}</span>
          <span v-if="navDistrictHint" class="nav-hint">{{ navDistrictHint }}</span>
          <div v-if="floorSummaries && floorSummaries.length && viewMode === 'floor'" class="floor-bar">
            <span class="floor-bar-label">Этажи:</span>
            <button
              v-for="f in floorSummaries"
              :key="f.floorId"
              class="floor-btn"
              :class="{ active: currentFloorId === f.floorId }"
              @click="goToFloor(f.floorId)"
            >
              {{ f.name }}<span v-if="f.deviceCount" class="floor-devices"> ({{ f.deviceCount }})</span>
            </button>
          </div>
          <span v-if="navLoading" class="nav-loading">Загрузка…</span>
          <span v-if="navError" class="error nav-error">{{ navError }}</span>
        </div>

        <div v-if="showTree" class="tree-panel">
          <div class="tree-panel-head">
            <strong>Навигация</strong>
            <label class="tree-filter"><input type="checkbox" v-model="treeBuildingsOnly" /> Только здания с устройствами</label>
            <button class="tree-close" @click="showTree = false">&times;</button>
          </div>
          <div class="tree-body">
            <div class="bookmark-list">
              <div class="tree-section-title">Закладки</div>
              <button type="button" class="tree-node-btn bookmark-add" @click="saveBookmark">+ Текущий вид</button>
              <button
                v-for="(bm, i) in bookmarks"
                :key="'bm-' + i"
                class="tree-node-btn"
                @click="openBookmark(bm)"
              >{{ bm.label }}</button>
            </div>
            <div class="tree-section-title">Дерево</div>
            <div v-if="!filteredTree.length" class="panel-empty-text">Нет данных</div>
            <TopologyTreeNode
              v-for="node in filteredTree"
              :key="node.id"
              :node="node"
              :depth="0"
              :expanded-map="treeExpanded"
              :floors-by-building="treeBuildingFloors"
              :loading-building-id="treeFloorsLoading"
              @toggle="onTreeToggle"
              @select="onTreeNodeClick"
              @load-floors="loadTreeBuildingFloors"
            />
          </div>
        </div>

        <div
          class="graph-wrap"
          :class="{ 'has-bg': backgroundUrl, 'floor-plan': viewMode === 'floor' && backgroundUrl }"
        >
          <img
            v-if="backgroundUrl && viewMode !== 'floor'"
            class="graph-bg"
            :src="backgroundUrl"
            alt=""
          />
          <div v-if="isBuildingPicker" class="floor-picker">
            <h3>{{ viewTitle }}</h3>
            <p class="floor-picker-hint">Выберите этаж для просмотра плана и устройств</p>
            <div class="floor-picker-grid">
              <button v-for="f in floorSummaries" :key="f.floorId" class="floor-card" @click="goToFloor(f.floorId)">
                <span class="floor-card-name">{{ f.name }}</span>
                <span class="floor-card-meta">{{ f.deviceCount || 0 }} устройств</span>
              </button>
            </div>
          </div>
          <v-network-graph
            v-else-if="showGraph"
            :key="graphViewKey"
            ref="networkGraph"
            :nodes="gNodes"
            :edges="gEdges"
            v-model:layouts="graphLayouts"
            @update:layouts="onGraphLayoutsUpdated"
            v-model:selected-nodes="selectedNodeIds"
            :configs="cfg"
            :layers="graphLayers"
            :event-handlers="graphEventHandlers"
            class="graph"
          >
            <template v-if="viewMode === 'floor' && backgroundUrl" #floor-plan>
              <GraphFloorBackground :href="backgroundUrl" />
            </template>
            <template v-if="viewMode === 'floor'" #override-node="{ nodeId }">
              <GraphDeviceNode
                :key="nodeId + ':' + edgeTick"
                :node-id="nodeId"
                :view-nodes="viewNodes"
                :s-map="sMap"
              />
            </template>
          </v-network-graph>
          <div v-else-if="navLoading" class="panel-empty"><div class="panel-empty-text">Загрузка топологии...</div></div>
          <div v-else class="panel-empty"><div class="panel-empty-text">Нет узлов на этом уровне. Двойной клик по области навигации или выберите этаж.</div></div>
        </div>

        <ContextMenu
          :visible="contextMenu.visible"
          :items="contextMenuItems"
          :position="contextMenu.position"
        />

        <NodeEditorModal
          :visible="editorModal.visible"
          :title="editorModalTitle"
          :form="editorModal.form"
          :mode="editorModal.mode || 'nav'"
          :saving="saving"
          :show-target="editorModal.isNew && editorModal.mode !== 'device'"
          :editor-err="editorErr"
          @close="closeEditorModal"
          @save="saveEditorModal"
        />
      </div>
    </div>
  </template>
</template>

<script>
import ApiMixin, { HISTORY_POLL } from "./mixins/ApiMixin.vue";
import LayersMixin from "./mixins/LayersMixin.vue";
import GraphMixin from "./mixins/GraphMixin.vue";
import MonitorMixin from "./mixins/MonitorMixin.vue";
import AdminMixin from "./mixins/AdminMixin.vue";
import LogsMixin from "./mixins/LogsMixin.vue";
import WebsocketMixin from "./mixins/WebsocketMixin.vue";
import ContextMenuMixin from "./mixins/ContextMenuMixin.vue";
import ContextMenu from "./components/ContextMenu.vue";
import NodeEditorModal from "./components/NodeEditorModal.vue";
import GraphDeviceNode from "./components/GraphDeviceNode.vue";
import GraphFloorBackground from "./components/GraphFloorBackground.vue";
import TopologyTreeNode from "./components/TopologyTreeNode.vue";
import SidePanelMixin from "./mixins/SidePanelMixin.vue";

export default {
  name: "App",

  components: { ContextMenu, NodeEditorModal, GraphDeviceNode, GraphFloorBackground, TopologyTreeNode },

  mixins: [
    ApiMixin,
    LayersMixin,
    SidePanelMixin,
    GraphMixin,
    MonitorMixin,
    AdminMixin,
    LogsMixin,
    WebsocketMixin,
    ContextMenuMixin,
  ],

  data() {
    return {
      token: localStorage.getItem("authToken") || "",
      profile: null,
      viewMode: "level",
      currentLevelId: null,
      currentBuildingId: null,
      currentFloorId: null,
      levelDetail: null,
      floorDetail: null,
      breadcrumbs: [],
      floorSummaries: [],
      viewNodes: {},
      viewEdges: {},
      viewLayouts: {},
      backgroundUrl: "",
      viewTitle: "",
      topologyTree: null,
      showTree: false,
      treeBuildingsOnly: false,
      treeExpanded: {},
      treeBuildingFloors: {},
      treeFloorsLoading: "",
      navLoading: false,
      navError: "",
      bookmarks: [],
      stations: [],
      sMap: {},
      selectedId: null,
      selectedNodeIds: [],
      collapsed: false,
      tab: "monitor",
      loginUser: "",
      loginPass: "",
      loginErr: "",
      loading: false,
      saving: false,
      saveErr: "",
      saveOk: "",
      history: [],
      historyFor: null,
      chartOk: false,
      edgeTick: 0,
      logs: [],
      wsConnected: false,
      _stomp: null,
      graphLayouts: { nodes: {} },
      _posTimers: {},
      _suppressPositionSave: false,
      _layoutBaseline: {},
      _graphDragging: false,
      _topologyPauseUntil: 0,
      _pendingPos: {},
      _draggedNodeIds: [],
      _layoutCache: {},
      _floorCoordScale: 1,
    };
  },

  watch: {
    treeBuildingsOnly(v) {
      if (this.showTree) this.loadTree(v);
    },
  },

  mounted() {
    this._persistViewState = () => {
      if (this.cacheLayoutsForCurrentView) this.cacheLayoutsForCurrentView();
      if (this.flushPendingPositionSaves) this.flushPendingPositionSaves();
    };
    window.addEventListener("beforeunload", this._persistViewState);
    window.addEventListener("pagehide", this._persistViewState);
    if (this.token) {
      this.boot().catch((e) => {
        this.token = "";
        localStorage.removeItem("authToken");
        if ((e && e.message) === "auth") {
          this.loginErr = "Сессия истекла. Войдите снова.";
        }
      });
    }
    this._t3 = setInterval(() => this.pollHistory(), HISTORY_POLL);
  },

  beforeUnmount() {
    if (this._persistViewState) {
      window.removeEventListener("beforeunload", this._persistViewState);
      window.removeEventListener("pagehide", this._persistViewState);
    }
    if (this.cacheLayoutsForCurrentView) this.cacheLayoutsForCurrentView();
    if (this.flushPendingPositionSaves) this.flushPendingPositionSaves();
    this.disconnectWebSocket();
    this.stopPollingFallback();
    clearInterval(this._t3);
    this.killChart();
  },

  updated() {
    if (this.token && this.tab === "monitor" && this.selectedId && !this.isSelectedGeoNode && !this.collapsed && !this.chartOk) {
      this.$nextTick(() => this.initChart());
    }
    if (this.tab === "logs") {
      this.$nextTick(() => this.scrollLogsToBottom());
    }
  },
};
</script>
