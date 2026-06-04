<template>
  <div v-if="visible" class="modal-overlay" @click.self="$emit('close')">
    <div class="node-editor-modal">
      <div class="modal-header">
        <div class="modal-title">{{ title }}</div>
        <button type="button" class="modal-close" @click="$emit('close')">&times;</button>
      </div>

      <div class="modal-tabs">
        <button
          v-for="tab in tabs"
          :key="tab.key"
          type="button"
          :class="{ active: activeTab === tab.key }"
          @click="activeTab = tab.key"
        >
          {{ tab.label }}
        </button>
      </div>

      <div class="modal-form">
        <template v-if="activeTab === 'main'">
          <div class="form-group">
            <label>Название</label>
            <input v-model="localForm.name" type="text" class="form-control" placeholder="Название узла" />
          </div>
          <div v-if="showTarget" class="form-group">
            <label>Целевой уровень (id)</label>
            <input v-model="localForm.targetLevelId" type="text" class="form-control" placeholder="district:elizovsky" />
          </div>
        </template>

        <template v-if="activeTab === 'styles'">
          <div class="form-group">
            <label>Форма</label>
            <div class="shape-picker">
              <div
                class="shape-option"
                :class="{ selected: localForm.shape === 'circle' }"
                @click="localForm.shape = 'circle'"
              >
                <svg width="28" height="28"><circle cx="14" cy="14" r="10" fill="#E85D04" /></svg>
              </div>
              <div
                class="shape-option"
                :class="{ selected: localForm.shape === 'rect' }"
                @click="localForm.shape = 'rect'"
              >
                <svg width="28" height="28"><rect x="4" y="4" width="20" height="20" rx="4" fill="#D00000" /></svg>
              </div>
            </div>
          </div>
          <div class="form-group">
            <label>Цвет фона</label>
            <div class="color-input-wrapper">
              <input v-model="localForm.color" type="text" class="form-control" />
              <input v-model="localForm.color" type="color" class="color-picker-input" />
            </div>
          </div>
          <div class="form-group">
            <label>Размер ({{ sizeLabel }})</label>
            <input v-model.number="localForm.size" type="range" :min="sizeMin" :max="sizeMax" step="1" />
            <span>{{ localForm.size }}</span>
          </div>
          <template v-if="mode === 'device'">
            <div class="form-group">
              <label>Цвет подписи</label>
              <div class="color-input-wrapper">
                <input v-model="localForm.labelColor" type="text" class="form-control" />
                <input v-model="localForm.labelColor" type="color" class="color-picker-input" />
              </div>
            </div>
            <div class="form-group">
              <label>Размер подписи</label>
              <input v-model.number="localForm.fontSize" type="range" min="8" max="28" step="1" />
              <span>{{ localForm.fontSize }}</span>
            </div>
            <div class="form-group form-row-inline">
              <input id="hideIconChk" v-model="localForm.hideIcon" type="checkbox" />
              <label for="hideIconChk">Без иконки (только фигура)</label>
            </div>
          </template>
        </template>

        <template v-if="activeTab === 'icon' && mode === 'device'">
          <div class="form-group">
            <label>Иконка (Font Awesome)</label>
            <div class="icon-picker-grid">
              <button
                v-for="preset in iconPresets"
                :key="preset.id"
                type="button"
                class="icon-picker-item"
                :class="{ selected: localForm.icon === preset.char }"
                @click="selectIcon(preset)"
              >
                <img class="icon-preview-img" :src="svgUrlForPreset(preset)" :alt="preset.label" width="22" height="22" />
                <span>{{ preset.label }}</span>
              </button>
            </div>
          </div>
        </template>
      </div>

      <div v-if="editorErr" class="error modal-form-error">{{ editorErr }}</div>

      <div class="modal-footer">
        <button type="button" class="btn btn-secondary" @click="$emit('close')">Отмена</button>
        <button type="button" class="btn btn-primary" :disabled="saving" @click="save">
          {{ saving ? "Сохранение..." : "Сохранить" }}
        </button>
      </div>
    </div>
  </div>
</template>

<script>
import {
  DEVICE_ICON_PRESETS,
  DEFAULT_DEVICE_LABEL_COLOR,
  FA_FONT_FAMILY,
  defaultIconForDeviceType,
  resolveDeviceLabelColor,
  svgUrlForPreset,
} from "../constants/deviceIcons.js";

export default {
  name: "NodeEditorModal",
  props: {
    visible: { type: Boolean, default: false },
    title: { type: String, default: "Редактирование узла" },
    form: { type: Object, default: () => ({}) },
    saving: { type: Boolean, default: false },
    showTarget: { type: Boolean, default: true },
    mode: { type: String, default: "nav" },
    editorErr: { type: String, default: "" },
  },
  emits: ["close", "save"],
  data() {
    return {
      activeTab: "main",
      localForm: {},
      iconPresets: DEVICE_ICON_PRESETS,
    };
  },
  computed: {
    tabs() {
      const base = [
        { key: "main", label: "Основные" },
        { key: "styles", label: "Стили" },
      ];
      if (this.mode === "device") {
        base.push({ key: "icon", label: "Иконка" });
      }
      return base;
    },
    sizeMin() {
      return this.mode === "device" ? 6 : 4;
    },
    sizeMax() {
      return this.mode === "device" ? 24 : 24;
    },
    sizeLabel() {
      return this.mode === "device" ? "диаметр на плане" : "радиус";
    },
  },
  watch: {
    form: {
      immediate: true,
      deep: true,
      handler(v) {
        const defaults = {
          id: "",
          name: "",
          targetLevelId: "",
          shape: "circle",
          color: "#E85D04",
          size: this.mode === "device" ? 10 : 8,
          icon: "",
          hideIcon: false,
          fontFamily: FA_FONT_FAMILY,
          labelColor: DEFAULT_DEVICE_LABEL_COLOR,
          fontSize: 10,
          deviceType: "",
        };
        this.localForm = Object.assign({}, defaults, v || {});
        if (this.mode === "device") {
          this.localForm.labelColor = resolveDeviceLabelColor(this.localForm);
        }
        if (this.mode === "device" && !this.localForm.icon && !this.localForm.hideIcon) {
          this.localForm.icon = defaultIconForDeviceType(this.localForm.deviceType);
        }
        if (!this.localForm.fontSize) {
          this.localForm.fontSize = this.localForm.size || 10;
        }
      },
    },
    visible(v) {
      if (v) this.activeTab = "main";
    },
  },
  methods: {
    svgUrlForPreset,
    selectIcon(preset) {
      this.localForm.icon = preset.char;
      this.localForm.hideIcon = false;
    },
    save() {
      this.$emit("save", Object.assign({}, this.localForm));
    },
  },
};
</script>
