"use strict";

// Bundled copy and assets. This page never accepts or processes passwords.
const messages = {
  zh: {
    pageTitle: "栖密 Qimi — 密码留在本地，轻松留给日常。",
    pageDescription: "栖密 1.1.0 是开源的 Android 本地密码管理器。了解白瓷界面、账号管理与密码生成，查看 APK 和使用限制。当前仅供合成资料测试。",
    bannerAlt: "栖密 Qimi 白瓷密码库合成示例，支持离线保存、主密码保护和快速查找。",
    skip: "跳到主要内容",
    homeLabel: "栖密 Qimi 首页",
    navLabel: "主导航",
    languageLabel: "选择语言",
    navProduct: "功能体验",
    navLocal: "本地存储",
    navRelease: "版本与下载",
    releasePill: "栖密 1.1.0 · 白瓷",
    heroLine1: "密码留在本地，",
    heroLine2: "轻松留给日常。",
    heroDescription: "栖密是一款开源的 Android 密码管理器。无需注册，离线就能整理账号、生成和查找密码。",
    downloadApk: "下载 Android 版",
    explore: "看实际界面",
    readLimits: "仅供合成资料测试，勿存真实密码",
    listAlt: "栖密 1.1.0 密码库，六条合成记录的密码均隐藏。底部可搜索或新增账号。",
    screensNote: "1.1.0 实际界面 · 合成示例数据",
    principlesLabel: "产品特点",
    principle1: "本机加密存储",
    principle2: "不申请联网权限",
    principle3: "源代码开放",
    productIndex: "功能体验",
    productTitle: "从记录到取用",
    productDescription: "在同一份记录里管理账号、密码、网址和备注。",
    featuresLabel: "选择功能查看实际界面",
    editTitle: "编辑账号",
    editText: "新建和编辑共用一张表单。网址和备注按需展开，放弃修改会保留原记录。",
    generateTitle: "生成密码",
    generateText: "简单、普通、复杂三档可选，默认普通 20 位。高级模式可选字符类型和 8–128 位长度。",
    detailTitle: "查看详情",
    detailText: "按名称、账号或域名搜索。打开详情，可分别复制账号和密码，也可短暂查看密码。",
    editAlt: "编辑个人邮箱记录，密码隐藏，网址与备注已展开。",
    generatorAlt: "密码生成面板选中普通模式，候选密码为 20 位，默认隐藏。",
    detailAlt: "个人邮箱详情，账号和密码旁分别有复制按钮，密码默认隐藏。",
    editCaption: "锁定后，未保存的修改会丢失。",
    generateCaption: "选用后还需保存，网站密码不会随之更改。",
    detailCaption: "显示的密码约 10 秒后自动隐藏。",
    localIndex: "本地存储",
    localTitle: "密码库留在手机里",
    localDescription: "栖密不申请联网权限，不提供云同步。无需注册账号，也没有可供恢复的云端副本。",
    viewSource: "在 GitHub 查看源码",
    local1Title: "用主密码解锁",
    local1Text: "账号、密码、网址和备注都保存在本机加密库里。主密码遗失后无法找回。",
    local2Title: "离开时自动锁定",
    local2Text: "切到后台或长时间未操作时，密码库会自动锁定。轻点锁形图标也能立即上锁。",
    local3Title: "复制后尝试清理",
    local3Text: "复制约 30 秒后或锁定时，栖密会尝试清除本次复制的内容。系统限制可能阻止清理。",
    releaseIndex: "版本与下载",
    releaseTitle: "栖密 1.1.0",
    releaseIntro: "全新白瓷界面，搜索和新增移到底部。升级请直接安装新版，勿卸载旧版或清除数据。",
    releaseNotes: "发行说明",
    checksum: "SHA-256 校验清单",
    limitsTitle: "仅用合成资料测试",
    limitsImportant: "请勿保管真实密码。卸载应用或清除数据会删除本机密码库。",
    limitsText: "暂不支持备份恢复、草稿、生物识别和自动填充。完整安全审查尚未完成，仍需实测能否排除系统云备份和设备迁移。",
    readProgress: "查看实现与验证记录",
    contributeTitle: "参与栖密",
    contributeText: "欢迎反馈问题，或贡献代码、测试与文档。反馈时请只使用合成资料。",
    githubAction: "前往 GitHub",
    footerTagline: "密码留在本地，轻松留给日常。",
    languageAnnouncement: "已切换为中文。"
  },
  en: {
    pageTitle: "Qimi — Passwords stay local. Everyday life feels lighter.",
    pageDescription: "Qimi 1.1.0 is an open-source, offline password manager for Android. Explore the Porcelain design, try the APK with sample data, and review current limits.",
    bannerAlt: "Qimi’s Porcelain vault with sample data, offline storage, master password protection, and quick search.",
    skip: "Skip to main content",
    homeLabel: "Qimi home",
    navLabel: "Main navigation",
    languageLabel: "Choose language",
    navProduct: "Features",
    navLocal: "Local storage",
    navRelease: "Download",
    releasePill: "Qimi 1.1.0 · Porcelain",
    heroLine1: "Passwords stay local.",
    heroLine2: "Everyday life feels lighter.",
    heroDescription: "An open-source password manager for Android. Organize accounts, generate passwords, and find them offline. No sign-up needed.",
    downloadApk: "Download APK",
    explore: "See the app",
    readLimits: "Test data only. No real passwords.",
    listAlt: "The Qimi 1.1.0 vault lists six sample entries with masked passwords and has search and add controls at the bottom.",
    screensNote: "Qimi 1.1.0 · Chinese interface · Sample data",
    principlesLabel: "At a glance",
    principle1: "Local encryption",
    principle2: "No internet permission",
    principle3: "Open source",
    productIndex: "Features",
    productTitle: "Inside your vault",
    productDescription: "Keep a username, password, website, and notes together in one entry.",
    featuresLabel: "Select a feature to see it in the app",
    editTitle: "Edit",
    editText: "Add and edit entries in one form. Expand website and notes when needed. Discard changes to keep the original.",
    generateTitle: "Generate",
    generateText: "Choose Simple, Normal, or Complex. Normal starts at 20 characters. Advanced settings let you choose character types and a length of 8–128.",
    detailTitle: "Details",
    detailText: "Search by name, username, or domain. Open an entry to briefly reveal its password, or copy the username or password.",
    editAlt: "An email entry with a masked password and the website and notes expanded.",
    generatorAlt: "Password generator with Normal selected, a masked 20-character suggestion, and advanced settings off.",
    detailAlt: "Email account details with separate copy buttons for the username and the masked password.",
    editCaption: "Locking the vault discards unsaved changes.",
    generateCaption: "Save after applying. This won’t change the password on the website.",
    detailCaption: "The password hides again after about 10 seconds.",
    localIndex: "Local storage",
    localTitle: "Your vault stays on your phone",
    localDescription: "Qimi doesn’t request internet access or sync to the cloud. There’s no account to create and no cloud copy to recover.",
    viewSource: "View source on GitHub",
    local1Title: "One master password",
    local1Text: "Your master password unlocks the encrypted vault on this device. If you forget it, there’s no reset.",
    local2Title: "Lock when you step away",
    local2Text: "The vault locks when Qimi goes into the background or after inactivity. Tap the lock icon to lock it at any time.",
    local3Title: "Clipboard cleanup",
    local3Text: "After about 30 seconds or when the vault locks, Qimi tries to clear what it copied. Android may prevent cleanup.",
    releaseIndex: "Download",
    releaseTitle: "Qimi 1.1.0",
    releaseIntro: "The new Porcelain design moves search and add to the bottom of the screen. Install over the previous version. Don’t uninstall or clear app data.",
    releaseNotes: "Release notes",
    checksum: "SHA-256 checksums",
    limitsTitle: "Use test data only",
    limitsImportant: "Don’t store real passwords. Uninstalling Qimi or clearing its data deletes your local vault.",
    limitsText: "Backup and restore, drafts, biometrics, and autofill are unavailable. A full security review is pending. Exclusion from system cloud backup and device transfers still needs testing.",
    readProgress: "View status and test results",
    contributeTitle: "Contribute to Qimi",
    contributeText: "Report an issue or contribute code, tests, or documentation. Use sample data only in reports.",
    githubAction: "Open GitHub",
    footerTagline: "Passwords stay local. Everyday life feels lighter.",
    languageAnnouncement: "Language changed to English."
  }
};

const storageKey = "qimi.site.language";
const languageButtons = document.querySelectorAll("[data-language]");
const languageNames = { zh: "zh-CN", en: "en" };

function readLanguage() {
  const requested = new URLSearchParams(location.search).get("lang");
  if (requested === "en" || requested === "zh") return requested;
  try {
    if (localStorage.getItem(storageKey) === "en") return "en";
  } catch {
    // Language selection also works with browser storage disabled.
  }
  return "zh";
}

function setLanguage(language) {
  const copy = messages[language];
  document.documentElement.lang = languageNames[language];
  document.title = copy.pageTitle;
  document.querySelector('meta[name="description"]').content = copy.pageDescription;
  document.querySelector('meta[property="og:title"]').content = copy.pageTitle;
  document.querySelector('meta[property="og:description"]').content = copy.pageDescription;
  document.querySelector('meta[property="og:image:alt"]').content = copy.bannerAlt;

  document.querySelectorAll("[data-i18n]").forEach((element) => {
    element.textContent = copy[element.dataset.i18n];
  });
  document.querySelectorAll("[data-i18n-aria]").forEach((element) => {
    element.setAttribute("aria-label", copy[element.dataset.i18nAria]);
  });
  document.querySelectorAll("[data-i18n-alt]").forEach((element) => {
    element.alt = copy[element.dataset.i18nAlt];
  });
  languageButtons.forEach((button) => {
    button.setAttribute("aria-pressed", String(button.dataset.language === language));
  });
  const readme = language === "en" ? "README.en.md" : "README.md";
  document.querySelector("[data-language-readme]").href =
    "https://github.com/chenzhiyong1994/qimi/blob/main/" + readme;
}

languageButtons.forEach((button) => {
  button.addEventListener("click", () => {
    const language = button.dataset.language;
    setLanguage(language);
    document.querySelector("#language-announcement").textContent = messages[language].languageAnnouncement;
    try {
      localStorage.setItem(storageKey, language);
    } catch {
      // The URL can preserve the language independently.
    }
    const url = new URL(location.href);
    url.searchParams.set("lang", language);
    try {
      history.replaceState(history.state, "", url);
    } catch {
      // Some browsers restrict history changes on file: URLs.
    }
  });
});

setLanguage(readLanguage());
window.addEventListener("pageshow", () => {
  // On file: reloads the root language may revert after the copy is applied.
  const language = document.querySelector('[data-language][aria-pressed="true"]').dataset.language;
  document.documentElement.lang = languageNames[language];
});

const tabList = document.querySelector('[role="tablist"]');
const tabs = [...tabList.querySelectorAll('[role="tab"]')];
const compactLayout = window.matchMedia("(max-width: 720px)");
function updateOrientation() {
  tabList.setAttribute("aria-orientation", compactLayout.matches ? "horizontal" : "vertical");
}
updateOrientation();
compactLayout.addEventListener("change", updateOrientation);

function selectFeature(selected) {
  tabs.forEach((tab) => {
    const active = tab === selected;
    tab.setAttribute("aria-selected", String(active));
    tab.tabIndex = active ? 0 : -1;
    document.getElementById(tab.getAttribute("aria-controls")).hidden = !active;
  });
}

tabs.forEach((tab, index) => {
  tab.addEventListener("click", () => selectFeature(tab));
  tab.addEventListener("keydown", (event) => {
    let next;
    switch (event.key) {
      case "ArrowDown":
      case "ArrowRight":
        next = (index + 1) % tabs.length;
        break;
      case "ArrowUp":
      case "ArrowLeft":
        next = (index + tabs.length - 1) % tabs.length;
        break;
      case "Home":
        next = 0;
        break;
      case "End":
        next = tabs.length - 1;
        break;
      default:
        return;
    }
    event.preventDefault();
    selectFeature(tabs[next]);
    tabs[next].focus();
  });
});
