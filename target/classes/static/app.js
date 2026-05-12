const API_BASE = '/api/players';

let currentPage = 0;
const currentSize = 10;
let editingPlayerId = null;
let goalsSortEnabled = false;

document.addEventListener('DOMContentLoaded', () => {
    showSection('dashboard');
    updateSortButtonLabel();
    loadDashboard();
    loadPlayers();
    loadTeams();

    document.getElementById('dashboardBtn').addEventListener('click', () => showSection('dashboard'));
    document.getElementById('playersBtn').addEventListener('click', () => showSection('players'));
    document.getElementById('addPlayerBtn').addEventListener('click', () => resetForm(true));

    document.getElementById('searchName').addEventListener('input', handleFilterChange);
    document.getElementById('filterTeam').addEventListener('change', handleFilterChange);
    document.getElementById('filterPosition').addEventListener('change', handleFilterChange);
    document.getElementById('sortGoalsBtn').addEventListener('click', toggleGoalsSort);

    document.getElementById('prevPage').addEventListener('click', () => changePage(-1));
    document.getElementById('nextPage').addEventListener('click', () => changePage(1));

    document.getElementById('playerForm').addEventListener('submit', savePlayer);
    document.getElementById('cancelEditBtn').addEventListener('click', () => resetForm(true));
    document.getElementById('backToPlayers').addEventListener('click', () => showSection('players'));
});

function showSection(sectionId) {
    document.querySelectorAll('.section').forEach(section => section.classList.remove('active'));
    document.getElementById(sectionId).classList.add('active');
}

async function loadDashboard() {
    try {
        const response = await fetch(`${API_BASE}/dashboard/total`);
        if (!response.ok) {
            throw new Error(await parseErrorResponse(response));
        }

        const total = await response.json();
        document.getElementById('totalPlayers').textContent = total;
    } catch (error) {
        console.error('Error loading dashboard:', error);
        showStatus(error.message || 'Unable to load dashboard data.', 'error');
    }
}

async function loadPlayers(page = 0) {
    currentPage = page;

    try {
        const response = await fetch(buildPlayersUrl(page));
        if (!response.ok) {
            throw new Error(await parseErrorResponse(response));
        }

        const data = await response.json();
        displayPlayers(data.content);
        updatePagination(data);
    } catch (error) {
        console.error('Error loading players:', error);
        displayPlayers([]);
        updatePagination({ totalElements: 0, first: true, last: true });
        showStatus(error.message || 'Unable to load players.', 'error');
    }
}

function buildPlayersUrl(page) {
    const params = new URLSearchParams({
        page,
        size: currentSize,
        sortBy: goalsSortEnabled ? 'goalsScored' : 'id',
        sortDirection: goalsSortEnabled ? 'desc' : 'asc'
    });

    const name = document.getElementById('searchName').value.trim();
    const team = document.getElementById('filterTeam').value;
    const position = document.getElementById('filterPosition').value;

    if (name) {
        params.set('name', name);
    }
    if (team) {
        params.set('team', team);
    }
    if (position) {
        params.set('position', position);
    }

    return `${API_BASE}?${params.toString()}`;
}

function displayPlayers(players) {
    const tbody = document.querySelector('#playersTable tbody');
    tbody.innerHTML = '';

    if (players.length === 0) {
        const emptyRow = document.createElement('tr');
        const emptyCell = document.createElement('td');
        emptyCell.colSpan = 7;
        emptyCell.textContent = 'No players found for the current filters.';
        emptyCell.className = 'empty-state';
        emptyRow.appendChild(emptyCell);
        tbody.appendChild(emptyRow);
        return;
    }

    players.forEach(player => {
        const row = document.createElement('tr');
        appendCell(row, player.id);

        const nameCell = document.createElement('td');
        const viewButton = document.createElement('button');
        viewButton.type = 'button';
        viewButton.className = 'link-button';
        viewButton.textContent = player.name;
        viewButton.addEventListener('click', () => viewPlayer(player.id));
        nameCell.appendChild(viewButton);
        row.appendChild(nameCell);

        appendCell(row, player.team);
        appendCell(row, player.position);
        appendCell(row, player.goalsScored);
        appendCell(row, player.assists);

        const actionCell = document.createElement('td');
        const editButton = document.createElement('button');
        editButton.type = 'button';
        editButton.textContent = 'Edit';
        editButton.addEventListener('click', () => editPlayer(player.id));

        const deleteButton = document.createElement('button');
        deleteButton.type = 'button';
        deleteButton.className = 'delete-btn';
        deleteButton.textContent = 'Delete';
        deleteButton.addEventListener('click', () => deletePlayer(player.id));

        actionCell.appendChild(editButton);
        actionCell.appendChild(deleteButton);
        row.appendChild(actionCell);
        tbody.appendChild(row);
    });
}

function appendCell(row, value) {
    const cell = document.createElement('td');
    cell.textContent = value;
    row.appendChild(cell);
}

function updatePagination(data) {
    const pageInfo = document.getElementById('pageInfo');
    const prevButton = document.getElementById('prevPage');
    const nextButton = document.getElementById('nextPage');

    if (!data.totalElements) {
        pageInfo.textContent = 'No results';
        prevButton.disabled = true;
        nextButton.disabled = true;
        return;
    }

    const totalPages = Math.max(data.totalPages, 1);
    pageInfo.textContent = `Page ${data.number + 1} of ${totalPages}`;
    prevButton.disabled = data.first;
    nextButton.disabled = data.last;
}

function changePage(delta) {
    const nextPage = currentPage + delta;
    if (nextPage < 0) {
        return;
    }

    clearStatus();
    loadPlayers(nextPage);
}

async function loadTeams() {
    const select = document.getElementById('filterTeam');
    const selectedValue = select.value;

    try {
        const response = await fetch(`${API_BASE}/teams`);
        if (!response.ok) {
            throw new Error(await parseErrorResponse(response));
        }

        const teams = await response.json();
        select.innerHTML = '<option value="">All Teams</option>';
        teams.forEach(team => {
            const option = document.createElement('option');
            option.value = team;
            option.textContent = team;
            select.appendChild(option);
        });
        select.value = teams.includes(selectedValue) ? selectedValue : '';
    } catch (error) {
        console.error('Error loading teams:', error);
        showStatus(error.message || 'Unable to load teams.', 'error');
    }
}

function handleFilterChange() {
    currentPage = 0;
    clearStatus();
    loadPlayers(0);
}

function toggleGoalsSort() {
    goalsSortEnabled = !goalsSortEnabled;
    updateSortButtonLabel();
    handleFilterChange();
}

function updateSortButtonLabel() {
    document.getElementById('sortGoalsBtn').textContent = goalsSortEnabled ? 'Clear Goal Sort' : 'Sort by Goals';
}

async function savePlayer(event) {
    event.preventDefault();
    clearStatus();

    const player = {
        name: document.getElementById('name').value.trim(),
        team: document.getElementById('team').value.trim(),
        position: document.getElementById('position').value,
        goalsScored: Number.parseInt(document.getElementById('goals').value, 10),
        assists: Number.parseInt(document.getElementById('assists').value, 10)
    };

    try {
        const method = editingPlayerId ? 'PUT' : 'POST';
        const url = editingPlayerId ? `${API_BASE}/${editingPlayerId}` : API_BASE;
        const response = await fetch(url, {
            method,
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(player)
        });

        if (!response.ok) {
            throw new Error(await parseErrorResponse(response));
        }

        showStatus(editingPlayerId ? 'Player updated successfully.' : 'Player added successfully.', 'success');
        resetForm(false);
        showSection('players');
        await Promise.all([loadPlayers(currentPage), loadDashboard(), loadTeams()]);
    } catch (error) {
        console.error('Error saving player:', error);
        showStatus(error.message || 'Unable to save player.', 'error');
    }
}

async function viewPlayer(id) {
    clearStatus();

    try {
        const response = await fetch(`${API_BASE}/${id}`);
        if (!response.ok) {
            throw new Error(await parseErrorResponse(response));
        }

        const player = await response.json();
        const playerInfo = document.getElementById('playerInfo');
        playerInfo.innerHTML = '';

        [
            ['Name', player.name],
            ['Team', player.team],
            ['Position', player.position],
            ['Goals Scored', player.goalsScored],
            ['Assists', player.assists]
        ].forEach(([label, value]) => {
            const paragraph = document.createElement('p');
            const strong = document.createElement('strong');
            strong.textContent = `${label}: `;
            paragraph.appendChild(strong);
            paragraph.append(value);
            playerInfo.appendChild(paragraph);
        });

        showSection('playerDetails');
    } catch (error) {
        console.error('Error viewing player:', error);
        showStatus(error.message || 'Unable to load player details.', 'error');
    }
}

async function editPlayer(id) {
    clearStatus();

    try {
        const response = await fetch(`${API_BASE}/${id}`);
        if (!response.ok) {
            throw new Error(await parseErrorResponse(response));
        }

        const player = await response.json();
        editingPlayerId = player.id;
        document.getElementById('formTitle').textContent = 'Edit Player';
        document.getElementById('submitBtn').textContent = 'Save Player';
        document.getElementById('cancelEditBtn').style.display = 'inline-block';
        document.getElementById('name').value = player.name;
        document.getElementById('team').value = player.team;
        document.getElementById('position').value = player.position;
        document.getElementById('goals').value = player.goalsScored;
        document.getElementById('assists').value = player.assists;
        showSection('addPlayer');
    } catch (error) {
        console.error('Error loading player for edit:', error);
        showStatus(error.message || 'Unable to load player for editing.', 'error');
    }
}

async function deletePlayer(id) {
    if (!confirm('Are you sure you want to delete this player?')) {
        return;
    }

    clearStatus();

    try {
        const response = await fetch(`${API_BASE}/${id}`, { method: 'DELETE' });
        if (!response.ok) {
            throw new Error(await parseErrorResponse(response));
        }

        showStatus('Player deleted successfully.', 'success');
        await Promise.all([loadPlayers(currentPage), loadDashboard(), loadTeams()]);
    } catch (error) {
        console.error('Error deleting player:', error);
        showStatus(error.message || 'Unable to delete player.', 'error');
    }
}

function resetForm(showFormSection) {
    editingPlayerId = null;
    document.getElementById('formTitle').textContent = 'Add New Player';
    document.getElementById('submitBtn').textContent = 'Add Player';
    document.getElementById('cancelEditBtn').style.display = 'none';
    document.getElementById('playerForm').reset();

    if (showFormSection) {
        showSection('addPlayer');
    }
}

function showStatus(message, type) {
    const statusMessage = document.getElementById('statusMessage');
    statusMessage.textContent = message;
    statusMessage.className = `status-message ${type}`;
    statusMessage.hidden = false;
}

function clearStatus() {
    const statusMessage = document.getElementById('statusMessage');
    statusMessage.textContent = '';
    statusMessage.className = 'status-message';
    statusMessage.hidden = true;
}

async function parseErrorResponse(response) {
    const responseText = await response.text();
    if (!responseText) {
        return `Request failed with status ${response.status}.`;
    }

    try {
        const errorBody = JSON.parse(responseText);
        if (errorBody.validationErrors) {
            return Object.values(errorBody.validationErrors).join(' ');
        }
        if (errorBody.message) {
            return errorBody.message;
        }
    } catch (error) {
        console.error('Error parsing API error response:', error);
    }

    return responseText;
}
