const API_URL = '/api/students';

const form = document.getElementById('student-form');
const idField = document.getElementById('student-id');
const nameField = document.getElementById('name');
const emailField = document.getElementById('email');
const courseField = document.getElementById('course');
const submitBtn = document.getElementById('submit-btn');
const cancelBtn = document.getElementById('cancel-btn');
const formMessage = document.getElementById('form-message');
const studentsBody = document.getElementById('students-body');

document.addEventListener('DOMContentLoaded', loadStudents);
form.addEventListener('submit', handleSubmit);
cancelBtn.addEventListener('click', resetForm);
studentsBody.addEventListener('click', handleTableClick);

async function loadStudents() {
    const response = await fetch(API_URL);
    const students = await response.json();
    renderStudents(students);
}

function renderStudents(students) {
    studentsBody.innerHTML = '';
    students.forEach(student => {
        const row = document.createElement('tr');
        row.innerHTML = `
            <td>${student.id}</td>
            <td>${student.name}</td>
            <td>${student.email}</td>
            <td>${student.course}</td>
            <td class="actions">
                <button type="button" class="button" data-action="edit" data-id="${student.id}">Edit</button>
                <button type="button" class="button danger" data-action="delete" data-id="${student.id}">Delete</button>
            </td>
        `;
        studentsBody.appendChild(row);
    });
}

async function handleTableClick(event) {
    const button = event.target.closest('button');
    if (!button) {
        return;
    }
    const id = button.dataset.id;
    if (button.dataset.action === 'edit') {
        await editStudent(id);
    } else if (button.dataset.action === 'delete') {
        await deleteStudent(id);
    }
}

async function editStudent(id) {
    const response = await fetch(`${API_URL}/${id}`);
    const student = await response.json();

    idField.value = student.id;
    nameField.value = student.name;
    emailField.value = student.email;
    courseField.value = student.course;

    submitBtn.textContent = 'Update Student';
    cancelBtn.hidden = false;
    clearErrors();
    formMessage.textContent = '';
}

function resetForm() {
    form.reset();
    idField.value = '';
    submitBtn.textContent = 'Add Student';
    cancelBtn.hidden = true;
    clearErrors();
}

async function handleSubmit(event) {
    event.preventDefault();
    clearErrors();

    const student = {
        name: nameField.value,
        email: emailField.value,
        course: courseField.value
    };

    const id = idField.value;
    const url = id ? `${API_URL}/${id}` : API_URL;
    const method = id ? 'PUT' : 'POST';

    const response = await fetch(url, {
        method,
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(student)
    });

    if (response.ok) {
        formMessage.textContent = id ? 'Student updated.' : 'Student added.';
        resetForm();
        await loadStudents();
        return;
    }

    if (response.status === 400) {
        const error = await response.json();
        showFieldErrors(error.fieldErrors);
    } else {
        formMessage.textContent = `Something went wrong (HTTP ${response.status}).`;
    }
}

async function deleteStudent(id) {
    if (!confirm('Delete this student?')) {
        return;
    }
    const response = await fetch(`${API_URL}/${id}`, { method: 'DELETE' });
    if (response.ok) {
        formMessage.textContent = 'Student deleted.';
        await loadStudents();
    } else {
        formMessage.textContent = `Could not delete student (HTTP ${response.status}).`;
    }
}

function showFieldErrors(fieldErrors) {
    if (!fieldErrors) {
        return;
    }
    Object.entries(fieldErrors).forEach(([field, message]) => {
        const errorEl = document.getElementById(`${field}-error`);
        if (errorEl) {
            errorEl.textContent = message;
        }
    });
}

function clearErrors() {
    document.querySelectorAll('.error').forEach(el => {
        el.textContent = '';
    });
}
