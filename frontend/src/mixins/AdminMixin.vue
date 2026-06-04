<script>
export default {
  methods: {
    editField(field) {
      if (!this.sel) return;
      const current = this.sel[field] || "";
      const label = {
        name: "Имя", ipAddress: "IP", macAddress: "MAC", operatingSystem: "ОС",
        domainName: "Домен", department: "Отдел", subnetMask: "Подсеть",
        gateway: "Шлюз", dnsServers: "DNS",
      }[field] || field;
      const val = prompt(label + ":", current);
      if (val === null) return;
      this.saveField(field, val);
    },

    saveField(field, value) {
      if (!this.sel) return;
      const body = {};
      body[field] = value;
      body.name = field === "name" ? value : this.sel.name;
      body.stationName = this.sel.stationName;
      body.deviceType = this.sel.deviceType;
      body.status = this.sel.status;

      this.saving = true;
      this.saveErr = "";
      this.saveOk = "";
      this.api("/nodes/" + this.sel.id, { method: "PUT", headers: this.hdr(), body: JSON.stringify(body) })
        .then(() => this.api("/monitor/stations", { headers: this.hdr() }))
        .then((s) => {
          this.setStations(s);
          this.saveOk = "Сохранено";
        })
        .catch(() => { this.saveErr = "Ошибка сохранения"; })
        .finally(() => { this.saving = false; });
    },

    openRemote() {
      const s = this.sel;
      if (!s) return;
      const t = (s.deviceType || "").toLowerCase();
      const u = t === "router" ? s.routerAdminUrl : t === "server" ? s.serverRemoteEndpoint : s.workstationRemoteEndpoint;
      if (u) window.open(u, "_blank");
      else alert("Endpoint не задан.");
    },

    del() {
      if (!this.selectedId || !confirm("Удалить устройство?")) return;
      this.api("/nodes/" + this.selectedId, { method: "DELETE", headers: this.hdr() })
        .then(() => {
          this.selectedId = null;
          this.selectedNodeIds = [];
          return Promise.all([
            this.refreshCurrentView(true),
            this.api("/monitor/stations", { headers: this.hdr() }),
          ]);
        })
        .then((res) => this.setStations(res[1]))
        .catch(() => alert("Ошибка удаления"));
    },
  },
};
</script>

<template><span style="display:none" aria-hidden="true" /></template>
