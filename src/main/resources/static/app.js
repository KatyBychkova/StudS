'use strict';
let token, me, selectedCourse;
const byId = id => document.getElementById(id);
const staff = () => me && ['TEACHER', 'ADMIN'].includes(me.role);
const canEdit = course => staff() && (me.role === 'ADMIN' || course.teacherId === me.id);

function message(text, error = false) {
  byId('message').textContent = text;
  byId('message').classList.toggle('error', error);
}

async function api(path, method = 'GET', body) {
  const response = await fetch('/api' + path, {
    method,
    headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: 'Bearer ' + token } : {}) },
    ...(body === undefined ? {} : { body: JSON.stringify(body) })
  });
  if (response.status === 204) return null;
  const data = await response.json();
  if (!response.ok) {
    const fields = Object.entries(data.fieldErrors || {}).map(([key, value]) => `${key}: ${value}`).join('\n');
    throw new Error([data.message || 'Не удалось выполнить запрос', fields].filter(Boolean).join('\n'));
  }
  return data;
}

function node(tag, text, parent, className) {
  const element = document.createElement(tag);
  if (text) element.textContent = text;
  if (className) element.className = className;
  parent.append(element);
  return element;
}

function button(parent, label, action) {
  const element = node('button', label, parent);
  element.type = 'button';
  element.addEventListener('click', () => run(action, element));
}

async function run(action, element) {
  if (element) element.disabled = true;
  try { await action(); } catch (error) { message(error.message, true); }
  finally { if (element) element.disabled = false; }
}

function form(parent, fields, label, action) {
  const element = node('form', '', parent);
  for (const [name, title, type = 'text'] of fields) {
    const wrapper = node('label', title, element);
    const input = node(type === 'textarea' ? 'textarea' : 'input', '', wrapper);
    if (type !== 'textarea') input.type = type;
    input.name = name;
    input.required = true;
    if (type === 'number') input.min = ['score', 'orderIndex'].includes(name) ? '0' : '1';
  }
  const submit = node('button', label, element);
  element.addEventListener('submit', event => {
    event.preventDefault();
    run(() => action(Object.fromEntries(new FormData(element))), submit);
  });
}

async function listCourses() {
  const courses = await api('/courses');
  byId('courses').replaceChildren();
  if (!courses.length) node('p', 'Пока нет курсов.', byId('courses'));
  for (const course of courses) button(byId('courses'), course.title, () => showCourse(course.id));
}

async function showCourse(id) {
  selectedCourse = id;
  const course = await api('/courses/' + id);
  const panel = byId('content');
  panel.replaceChildren();
  node('h2', course.title, panel);
  node('p', course.description, panel);
  node('p', `Категория: ${course.category}. Теги: ${(course.tags || []).map(t => t.name).join(', ') || 'нет'}`, panel, 'muted');
  if (me.role === 'STUDENT') {
    const enrolled = (await api('/enrollments/student/' + me.id)).some(e => e.courseId === id);
    button(panel, enrolled ? 'Отписаться от курса' : 'Записаться на курс', async () => {
      if (enrolled) await api(`/enrollments?userId=${me.id}&courseId=${id}`, 'DELETE');
      else await api('/enrollments', 'POST', { userId: me.id, courseId: id });
      message(enrolled ? 'Вы отписались от курса.' : 'Вы записаны на курс.');
      await showCourse(id);
    });
  }
  if (canEdit(course)) {
    form(panel, [['title', 'Название модуля'], ['orderIndex', 'Порядковый номер', 'number']], 'Добавить модуль', async values => {
      await api(`/courses/${id}/modules`, 'POST', { ...values, orderIndex: Number(values.orderIndex) });
      await showCourse(id); message('Модуль добавлен.');
    });
  }
  for (const module of course.modules || []) {
    const block = node('article', '', panel);
    node('h3', module.title, block);
    if (module.quizId) button(block, 'Открыть тест', () => showQuiz(module.quizId, block));
    else if (canEdit(course)) form(block, [['title', 'Название теста']], 'Создать тест', async values => {
      await api('/quizzes', 'POST', { ...values, moduleId: module.id });
      await showCourse(id); message('Тест создан.');
    });
    for (const lesson of module.lessons || []) {
      node('h4', lesson.title, block);
      node('p', lesson.content, block, 'lesson-text');
      for (const assignment of await api('/assignments/lesson/' + lesson.id)) {
        const homework = node('article', '', block);
        node('h4', assignment.title, homework);
        node('p', assignment.description, homework, 'lesson-text');
        node('p', `Максимум: ${assignment.maxScore}. Срок: ${assignment.dueDate || 'не задан'}`, homework, 'muted');
        if (me.role === 'STUDENT') form(homework, [['content', 'Ваше решение', 'textarea']], 'Отправить решение', async values => {
          await api(`/assignments/${assignment.id}/submit`, 'POST', { ...values, studentId: me.id });
          message('Решение отправлено.'); await showResults();
        });
        if (canEdit(course)) button(homework, 'Посмотреть решения', async () => {
          const list = node('div', '', homework);
          for (const submission of await api(`/assignments/${assignment.id}/submissions`)) {
            node('p', `Студент #${submission.studentId}: ${submission.content}. Балл: ${submission.score ?? 'не проверено'}`, list);
            form(list, [['score', 'Оценка', 'number'], ['feedback', 'Комментарий']], 'Оценить', async values => {
              await api(`/submissions/${submission.id}/grade`, 'PUT', { ...values, score: Number(values.score) });
              message('Оценка сохранена.');
            });
          }
          if (!list.childElementCount) node('p', 'Решений пока нет.', list);
        });
      }
      if (canEdit(course)) form(block, [['title', 'Название задания'], ['description', 'Условие', 'textarea'], ['maxScore', 'Максимальный балл', 'number']], 'Добавить задание', async values => {
        await api('/assignments', 'POST', { ...values, lessonId: lesson.id, maxScore: Number(values.maxScore) });
        await showCourse(id); message('Задание добавлено.');
      });
    }
    if (canEdit(course)) form(block, [['title', 'Название урока'], ['content', 'Материалы урока', 'textarea']], 'Добавить урок', async values => {
      await api(`/modules/${module.id}/lessons`, 'POST', values);
      await showCourse(id); message('Урок добавлен.');
    });
  }
}

async function showQuiz(id, parent) {
  const quiz = await api('/quizzes/' + id);
  const panel = node('article', '', parent);
  node('h4', quiz.title, panel);
  if (staff()) {
    for (const question of quiz.questions) {
      node('p', question.text, panel);
      for (const option of question.options) node('p', `${option.correct ? '✓' : '—'} ${option.text}`, panel);
      form(panel, [['text', 'Вариант ответа'], ['correct', 'Правильный (true / false)']], 'Добавить вариант', async values => {
        if (!['true', 'false'].includes(values.correct)) throw new Error('Укажите true или false.');
        await api(`/quizzes/questions/${question.id}/options`, 'POST', { text: values.text, correct: values.correct === 'true' });
        await showCourse(selectedCourse); message('Вариант добавлен. Откройте тест снова.');
      });
    }
    form(panel, [['text', 'Новый вопрос']], 'Добавить вопрос с одиночным выбором', async values => {
      await api(`/quizzes/${id}/questions`, 'POST', { ...values, type: 'SINGLE_CHOICE' });
      await showCourse(selectedCourse); message('Вопрос добавлен. Откройте тест, чтобы добавить варианты.');
    });
    return;
  }
  if (!quiz.questions.length) { node('p', 'Преподаватель ещё не добавил вопросы.', panel); return; }
  const attempt = node('form', '', panel);
  for (const question of quiz.questions) {
    const group = node('fieldset', '', attempt);
    node('legend', question.text, group);
    for (const option of question.options) {
      const label = node('label', '', group, 'answer');
      const input = node('input', '', label);
      input.type = question.type === 'SINGLE_CHOICE' ? 'radio' : 'checkbox';
      input.name = String(question.id); input.value = String(option.id);
      node('span', option.text, label);
    }
  }
  const submit = node('button', 'Завершить тест', attempt);
  attempt.addEventListener('submit', event => {
    event.preventDefault();
    run(async () => {
      const values = new FormData(attempt);
      const answers = Object.fromEntries(quiz.questions.map(q => [q.id, values.getAll(String(q.id)).map(Number)]));
      const result = await api(`/quizzes/${id}/attempts`, 'POST', { studentId: me.id, answers });
      message(`Тест завершён. Ваш результат: ${result.score} из 100.`); await showResults();
    }, submit);
  });
}

async function showResults() {
  const panel = byId('results'); panel.replaceChildren();
  for (const result of await api(`/assignments/student/${me.id}/submissions`))
    node('p', `Задание #${result.assignmentId}: ${result.score ?? 'ожидает проверки'} ${result.feedback || ''}`, panel);
  for (const result of await api(`/quizzes/student/${me.id}/results`))
    node('p', `Тест #${result.quizId}: ${result.score}/100`, panel);
  if (!panel.childElementCount) node('p', 'Пока нет результатов.', panel);
}

byId('login-form').addEventListener('submit', event => {
  event.preventDefault();
  run(async () => {
    const result = await api('/auth/login', 'POST', { email: byId('email').value, password: byId('password').value });
    token = result.accessToken; me = await api('/users/me');
    byId('password').value = '';
    byId('identity').textContent = `${me.name} · ${me.role}`;
    byId('login-panel').hidden = true; byId('workspace').hidden = false;
    byId('create-panel').hidden = !staff(); byId('student-panel').hidden = me.role !== 'STUDENT';
    byId('categories').replaceChildren();
    for (const category of await api('/categories')) {
      const option = node('option', category.name, byId('categories')); option.value = category.id;
    }
    await listCourses(); if (me.role === 'STUDENT') await showResults();
    message('Вы вошли. Выберите курс.');
  });
});
byId('course-form').addEventListener('submit', event => {
  event.preventDefault();
  run(async () => {
    const values = Object.fromEntries(new FormData(event.target));
    const course = await api('/courses', 'POST', { ...values, categoryId: Number(values.categoryId), teacherId: me.id });
    await listCourses(); await showCourse(course.id); message('Курс создан.');
  });
});
byId('refresh-results').addEventListener('click', () => run(showResults));
byId('logout').addEventListener('click', () => {
  token = undefined; me = undefined; selectedCourse = undefined;
  byId('workspace').hidden = true; byId('login-panel').hidden = false;
  byId('content').replaceChildren(); message('Вы вышли.');
});
