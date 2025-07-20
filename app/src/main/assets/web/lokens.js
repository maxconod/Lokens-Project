//lokens.js

"use strict";


function create_ledger(){
    backend("lokens:create" + " " + myId);
}

function ledger_get_balance(id) {
    var account = tremola.lokens_ledger[id];
    if (!account) return 0;
    var debits = account.createdAmount;
    // Add up all values in account.ackFrom
    if (account.ackFrom) {
        for (let key in account.ackFrom) {
            if (account.ackFrom.hasOwnProperty(key)) {
                debits += account.ackFrom[key];
            }
        }
    }
    var credits = account.burnedAmount;
    // Add up all values in account.givenTo
    if (account.givenTo) {
        for (let key in account.givenTo) {
            if (account.givenTo.hasOwnProperty(key)) {
                credits += account.givenTo[key];
            }
        }
    }
    return debits - credits;
}

function load_lokens_page() {
    // Retrieve the balance from tremola.lokens_log
    var balance = ledger_get_balance(myId);

    // Get the balance container div
    var balanceDiv = document.getElementById('balance_container');
    if (balanceDiv) {
        balanceDiv.textContent = 'Account Balance: ' + balance;
    }
}

function button_create_lokens() {
    let amountInput = document.getElementById('lokens_create_amount');
    if (!amountInput || !amountInput.value || Number(amountInput.value) <= 0) return;

    let amount = amountInput.value;
    backend("lokens:createLokens" + " " + amount + " " + JSON.stringify(tremola.lokens_ledger));
    amountInput.value = '';
}



function button_send_lokens() {
    // Immediately return if no amount is specified
    let amountInput = document.getElementById('lokens_amount');
    if (!amountInput || !amountInput.value || Number(amountInput.value) <= 0) return;
    let amount = amountInput.value;

    // Only show and populate the overlay, do not create it
    let overlay = document.getElementById('send-lokens-overlay');
    if (!overlay) return;
    overlay.style.display = 'flex';

    // Update the popup title with the amount
    let titleElem = overlay.querySelector('h3');
    if (titleElem) {
        titleElem.textContent = `Send ${amount} Lokens to :`;
    }

    // Populate the contact list as a dropdown (excluding myself)
    let contactListDiv = document.getElementById('send-lokens-contact-list');
    if (!contactListDiv) return;
    contactListDiv.innerHTML = '';

    let select = document.createElement('select');
    select.id = 'send-lokens-contact-select';
    select.style.width = '100%';
    select.style.fontSize = '16px';
    select.style.padding = '8px';
    select.style.borderRadius = '6px';
    select.style.border = '1px solid #ccc';

    let hasContacts = false;
    for (let id in tremola.contacts) {
        if (id === myId) continue; // skip myself
        let c = tremola.contacts[id];
        if (c.forgotten) continue;
        let option = document.createElement('option');
        option.value = id;
        option.textContent = c.alias + ' (' + id.substring(0, 8) + '...)';
        select.appendChild(option);
        hasContacts = true;
    }
    if (!hasContacts) {
        let option = document.createElement('option');
        option.value = '';
        option.textContent = 'No contacts available';
        select.appendChild(option);
        select.disabled = true;
    }
    contactListDiv.appendChild(select);
}

function confirm_send_lokens() {
    // Retrieve selected contact and amount
    const select = document.getElementById('send-lokens-contact-select');
    const amountInput = document.getElementById('lokens_amount');
    const overlay = document.getElementById('send-lokens-overlay');
    let selectedContact = select ? select.value : null;
    let amount = amountInput ? amountInput.value : null;

    // Reset both fields to defaults
    if (select) select.selectedIndex = 0;
    if (amountInput) amountInput.value = '';

    // Hide the overlay
    if (overlay) overlay.style.display = 'none';

    const ledger = JSON.stringify(tremola.lokens_ledger); // Stringify into JSON

    backend("lokens:send "+ ledger + " " + amount + " " + selectedContact);

}
