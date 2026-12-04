<template>
  <div class="vue-counter">
    <h2>Hello from Vue</h2>

    <p>
      This small component is mounted inside your existing Thymeleaf page.
    </p>

    <button class="btn btn-success" type="button" @click="count++">
      Vue count: {{ count }}
    </button>
  </div>
</template>

<script setup>
import {ref} from 'vue';

const count = ref(0);
</script>

<style scoped>
.vue-counter {
  /*margin-top: 1.5rem;*/
  padding: 1rem;
  border: 1px solid #b7dfb9;
  border-radius: 0.5rem;
  background: #f3fff4;
}
</style>
