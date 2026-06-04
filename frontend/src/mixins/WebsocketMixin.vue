<script>

import SockJS from "sockjs-client";

import { Client } from "@stomp/stompjs";

import { STATION_POLL, TOPO_POLL, LOG_POLL } from "./ApiMixin.vue";



const WS_URL = import.meta.env.VITE_WS_URL || "/ws";



export default {

  methods: {

    wsUrl() {

      return WS_URL;

    },



    connectWebSocket() {

      if (!this.token) {

        this.wsConnected = false;

        return Promise.resolve(false);

      }

      if (this._stomp && this._stomp.connected) {

        return Promise.resolve(true);

      }



      return new Promise((resolve) => {

        this.disconnectWebSocket();



        const client = new Client({

          webSocketFactory: () => new SockJS(this.wsUrl()),

          connectHeaders: { Authorization: "Bearer " + this.token },

          reconnectDelay: 5000,

          heartbeatIncoming: 10000,

          heartbeatOutgoing: 10000,

          debug: () => {},

          onConnect: () => {

            this.wsConnected = true;

            this._wsFailCount = 0;

            client.subscribe("/topic/stations", (msg) => {
              try {
                const payload = JSON.parse(msg.body);
                if (Array.isArray(payload)) {
                  this.setStations(payload);
                }
              } catch (e) {
                console.warn("WS /topic/stations parse failed:", e);
              }
            });

            client.subscribe("/topic/station-updates", (msg) => {
              try {
                const station = JSON.parse(msg.body);
                if (station && station.id && this.applyStationPatch) {
                  this.applyStationPatch(station);
                }
              } catch (e) {
                console.warn("WS /topic/station-updates parse failed:", e);
              }
            });

            // Topology layout is loaded on navigation; do not reload the map on every metrics tick.

            client.subscribe("/topic/logs", (msg) => {

              try {

                const lines = JSON.parse(msg.body);

                if (!Array.isArray(lines)) return;

                for (let i = 0; i < lines.length; i++) this.logs.push(lines[i]);

                if (this.logs.length > 500) this.logs = this.logs.slice(-300);

              } catch (e) { /* ignore */ }

            });

            resolve(true);

          },

          onStompError: () => {

            this.wsConnected = false;

            resolve(false);

          },

          onWebSocketClose: () => {

            this.wsConnected = false;

          },

        });



        this._stomp = client;

        client.activate();

      });

    },



    disconnectWebSocket() {

      if (this._stomp) {

        try { this._stomp.deactivate(); } catch (e) { /* ignore */ }

        this._stomp = null;

      }

      this.wsConnected = false;

    },



    startPollingFallback() {

      this.stopPollingFallback();

      this._t1 = setInterval(() => this.pollStations(), STATION_POLL);

      this._t2 = setInterval(() => this.pollTopo(), TOPO_POLL);

      this._t4 = setInterval(() => this.pollLogs(), LOG_POLL);

    },



    stopPollingFallback() {

      if (this._t1) { clearInterval(this._t1); this._t1 = null; }

      if (this._t2) { clearInterval(this._t2); this._t2 = null; }

      if (this._t4) { clearInterval(this._t4); this._t4 = null; }

    },



    initRealtime() {

      if (!this.token) return Promise.resolve();

      return this.connectWebSocket().then((ok) => {
        this.startPollingFallback();
        if (!ok) console.warn("WebSocket unavailable — using HTTP polling for stations");
      });

    },

  },

};

</script>



<template><span style="display:none" aria-hidden="true" /></template>

